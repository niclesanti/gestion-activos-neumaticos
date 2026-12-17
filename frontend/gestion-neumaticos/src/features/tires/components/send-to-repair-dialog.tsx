import { zodResolver } from "@hookform/resolvers/zod"
import {
  EllipsisIcon,
  FlameIcon,
  LayersIcon,
  Loader2Icon,
  RecycleIcon,
  WrenchIcon,
  type LucideIcon,
} from "lucide-react"
import { Controller, useForm, useWatch } from "react-hook-form"
import { useTranslation } from "react-i18next"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import {
  Field,
  FieldError,
  FieldGroup,
  FieldLabel,
  FieldLegend,
  FieldSet,
} from "@/components/ui/field"
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group"
import { ScrollArea } from "@/components/ui/scroll-area"
import { Textarea } from "@/components/ui/textarea"
import type { TireDetail } from "@/features/tires/api/tires-api"
import { PagedOptionList } from "@/features/tires/components/paged-option-list"
import { useRepairServicePages } from "@/features/tires/hooks/use-repair-service-pages"
import { useSendToRepair } from "@/features/tires/hooks/use-send-to-repair"
import { flattenPages } from "@/features/tires/lib/flatten-pages"
import {
  REPAIR_TYPES,
  sendToRepairSchema,
  type RepairType,
  type SendToRepairInput,
  type SendToRepairValues,
} from "@/features/tires/schemas/send-to-repair-schema"
import { getHttpStatus } from "@/lib/api/client"
import { notify } from "@/lib/toast"

/** Alto de la lista: tres tarjetas (menos solo si la pantalla no da). */
const LIST_HEIGHT = "h-[min(13.5rem,40svh)]"

const EMPTY_VALUES: SendToRepairInput = {
  servicioPublicId: "",
  tipoReparacion: undefined as unknown as RepairType,
  comentario: "",
}

const REPAIR_TYPE_ICONS: Record<RepairType, LucideIcon> = {
  HOMBROS: LayersIcon,
  RECAPADO: RecycleIcon,
  VULCANIZADO: FlameIcon,
  OTROS: EllipsisIcon,
}

/**
 * Envío de un neumático a un servicio de reparación (HU-36): servicio de
 * destino y tipo de reparación obligatorios, comentario opcional. No ejecuta
 * nada hasta confirmar.
 */
export function SendToRepairDialog({
  tire,
  open,
  onOpenChange,
  onRefreshTire,
}: {
  tire: TireDetail
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Vuelve a leer la ficha (tras un 409). */
  onRefreshTire: () => Promise<unknown>
}) {
  const { t } = useTranslation("tires")
  const services = useRepairServicePages()
  const send = useSendToRepair(tire.publicId)
  const {
    control,
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<SendToRepairInput, unknown, SendToRepairValues>({
    resolver: zodResolver(sendToRepairSchema),
    defaultValues: EMPTY_VALUES,
  })
  const selectedService = useWatch({ control, name: "servicioPublicId" })
  const selectedType = useWatch({ control, name: "tipoReparacion" })

  const serial = tire.numeroSerie ?? t("list.noSerialNumber")
  const centerName =
    tire.situacionOperativaVigente === "EN_STOCK"
      ? tire.ubicacion.centroAlmacenamiento
      : null
  const options = flattenPages(services.data)

  function handleOpenChange(next: boolean) {
    if (send.isPending) return
    if (!next) reset(EMPTY_VALUES)
    onOpenChange(next)
  }

  const confirm = handleSubmit((values) => {
    const service = options.find(
      (option) => option.publicId === values.servicioPublicId
    )
    send.mutate(values, {
      onSuccess: () => {
        notify.success({
          titleKey: "tires:repair.feedback.sent",
          descriptionKey: "tires:repair.feedback.description",
          values: { serial, service: service?.nombre ?? "" },
        })
        handleOpenChange(false)
      },
      onError: (error) => {
        const status = getHttpStatus(error)
        if (status === 409) {
          void onRefreshTire()
          handleOpenChange(false)
          notify.error({ titleKey: "tires:repair.errors.conflict" })
        } else if (status === 404) {
          void services.refetch()
          reset({ ...EMPTY_VALUES, tipoReparacion: values.tipoReparacion })
          notify.error({ titleKey: "tires:repair.errors.notFound" })
        } else if (status === 403) {
          notify.error({ titleKey: "tires:repair.errors.forbidden" })
        } else {
          notify.error({ titleKey: "tires:repair.errors.unexpected" })
        }
      },
    })
  })

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      {/* Margen fijo de 2rem arriba y abajo; header y footer quedan fijos y
          solo el formulario scrollea dentro del ScrollArea. */}
      <DialogContent className="flex max-h-[calc(100dvh-4rem)] flex-col gap-0 p-0 sm:max-w-md">
        <DialogHeader className="px-6 pt-6 pb-4">
          <DialogTitle>{t("repair.title", { serial })}</DialogTitle>
          <DialogDescription>
            {centerName
              ? t("repair.leavesCenter", { center: centerName })
              : t("repair.description")}
          </DialogDescription>
        </DialogHeader>

        {/* El Viewport del ScrollArea mide h-full, que no resuelve contra un
            padre con solo max-height: se lo vuelve un ítem flex para que
            tome el alto que le deja el dialog y scrollee adentro. */}
        <ScrollArea className="flex min-h-0 flex-1 flex-col *:data-[slot=scroll-area-viewport]:min-h-0 *:data-[slot=scroll-area-viewport]:flex-1">
          <form
            id="send-to-repair-form"
            onSubmit={confirm}
            noValidate
            // Un fieldset mide al menos su min-content: dentro del viewport
            // con scroll se ensancharía hasta el texto completo de las tarjetas.
            className="px-6 py-2 [&_fieldset]:min-w-0"
          >
            <FieldGroup>
              <FieldSet>
                <FieldLegend variant="label">
                  {t("repair.service.label")}
                </FieldLegend>
                <Controller
                  control={control}
                  name="servicioPublicId"
                  render={({ field }) => (
                    <PagedOptionList
                      query={services}
                      options={options}
                      value={field.value || null}
                      onValueChange={field.onChange}
                      disabled={send.isPending}
                      ariaLabel={t("repair.service.label")}
                      idPrefix="repair-service"
                      listHeight={LIST_HEIGHT}
                      skeletonCount={3}
                      icon={WrenchIcon}
                      renderBadges={(service) => (
                        <Badge variant="outline">
                          {t("repair.service.load", {
                            count: service.cantidadNeumaticosEnReparacion,
                          })}
                        </Badge>
                      )}
                      errorTitle={t("repair.service.error.title")}
                      errorDescription={t("repair.service.error.description")}
                      emptyTitle={t("repair.service.empty.title")}
                      emptyDescription={t("repair.service.empty.description")}
                      loadMoreError={t("repair.service.loadMoreError")}
                    />
                  )}
                />
                {errors.servicioPublicId?.message ? (
                  <FieldError>
                    {t(
                      errors.servicioPublicId.message as "validation.required"
                    )}
                  </FieldError>
                ) : null}
              </FieldSet>

              <FieldSet>
                <FieldLegend variant="label">
                  {t("repair.type.label")}
                </FieldLegend>
                <Controller
                  control={control}
                  name="tipoReparacion"
                  render={({ field }) => (
                    <RadioGroup
                      aria-label={t("repair.type.label")}
                      value={field.value ?? null}
                      onValueChange={(value) => field.onChange(String(value))}
                      className="grid-cols-2 gap-2"
                    >
                      {REPAIR_TYPES.map((type) => {
                        const id = `repair-type-${type}`
                        const Icon = REPAIR_TYPE_ICONS[type]
                        return (
                          <label
                            key={type}
                            htmlFor={id}
                            className="flex h-11 cursor-pointer items-center gap-2 rounded-2xl border px-3 text-sm transition-colors hover:bg-muted/50 has-data-checked:border-primary has-data-checked:bg-primary/5 has-data-disabled:cursor-not-allowed has-data-disabled:opacity-60 has-data-disabled:hover:bg-transparent"
                          >
                            <RadioGroupItem
                              id={id}
                              value={type}
                              disabled={send.isPending}
                            />
                            <Icon
                              className="size-4 shrink-0 text-muted-foreground"
                              aria-hidden="true"
                            />
                            {t(`repair.types.${type}`)}
                          </label>
                        )
                      })}
                    </RadioGroup>
                  )}
                />
                {errors.tipoReparacion?.message ? (
                  <FieldError>
                    {t(errors.tipoReparacion.message as "validation.required")}
                  </FieldError>
                ) : null}
              </FieldSet>

              <Field data-invalid={errors.comentario ? true : undefined}>
                <FieldLabel htmlFor="send-to-repair-comment">
                  {t("repair.comment.label")}
                </FieldLabel>
                <Textarea
                  id="send-to-repair-comment"
                  rows={3}
                  placeholder={t("repair.comment.placeholder")}
                  disabled={send.isPending}
                  aria-invalid={errors.comentario ? true : undefined}
                  {...register("comentario")}
                />
                {errors.comentario?.message ? (
                  <FieldError>
                    {t(
                      errors.comentario.message as "validation.commentTooLong"
                    )}
                  </FieldError>
                ) : null}
              </Field>
            </FieldGroup>
          </form>
        </ScrollArea>

        <DialogFooter className="px-6 pt-4 pb-6">
          <Button
            type="button"
            variant="outline"
            disabled={send.isPending}
            onClick={() => handleOpenChange(false)}
          >
            {t("repair.cancel")}
          </Button>
          <Button
            type="submit"
            form="send-to-repair-form"
            disabled={!selectedService || !selectedType || send.isPending}
          >
            {send.isPending ? <Loader2Icon className="animate-spin" /> : null}
            {send.isPending ? t("repair.submitting") : t("repair.confirm")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
