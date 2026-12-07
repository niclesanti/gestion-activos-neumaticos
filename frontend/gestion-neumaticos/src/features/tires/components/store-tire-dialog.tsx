import * as React from "react"

import { Loader2Icon, WarehouseIcon } from "lucide-react"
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
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty"
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group"
import { ScrollArea } from "@/components/ui/scroll-area"
import { Skeleton } from "@/components/ui/skeleton"
import type { TireDetail } from "@/features/tires/api/tires-api"
import { LoadMore } from "@/features/tires/components/load-more"
import { useStorageCenterPages } from "@/features/tires/hooks/use-storage-center-pages"
import { useStoreTire } from "@/features/tires/hooks/use-store-tire"
import { formatAddress } from "@/lib/address"
import { getHttpStatus } from "@/lib/api/client"
import { notify } from "@/lib/toast"
import { cn } from "@/lib/utils"

/** Alto de la lista: cinco tarjetas (menos solo si la pantalla no da). */
const LIST_HEIGHT = "h-[min(22rem,55svh)]"

/**
 * Ingreso de un neumático a un centro de almacenamiento (HU-39). Si ya está en
 * stock, la misma acción lo traslada a otro centro. No ejecuta nada hasta
 * confirmar; el centro donde ya está queda deshabilitado.
 */
export function StoreTireDialog({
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
  const centers = useStorageCenterPages()
  const store = useStoreTire(tire.publicId)
  const [selected, setSelected] = React.useState<string | null>(null)

  const serial = tire.numeroSerie ?? t("list.noSerialNumber")
  const isInStock = tire.situacionOperativaVigente === "EN_STOCK"
  const currentName = isInStock ? tire.ubicacion.centroAlmacenamiento : null
  // Puede estar en una página todavía no cargada: se marca cuando aparece.
  const currentPublicId = isInStock
    ? tire.ubicacion.centroAlmacenamientoPublicId
    : null
  // Un alta entre dos páginas puede correr un centro y repetirlo.
  const options = [
    ...new Map(
      centers.data?.pages
        .flatMap((page) => page.content)
        .map((center) => [center.publicId, center])
    ).values(),
  ]

  function handleOpenChange(next: boolean) {
    if (store.isPending) return
    if (!next) setSelected(null)
    onOpenChange(next)
  }

  function confirm() {
    if (!selected) return
    const center = options.find((option) => option.publicId === selected)
    store.mutate(selected, {
      onSuccess: () => {
        notify.success({
          titleKey: isInStock
            ? "tires:store.feedback.moved"
            : "tires:store.feedback.stored",
          descriptionKey: "tires:store.feedback.description",
          values: { serial, center: center?.nombre ?? "" },
        })
        handleOpenChange(false)
      },
      onError: (error) => {
        const status = getHttpStatus(error)
        if (status === 409) {
          void onRefreshTire()
          handleOpenChange(false)
          notify.error({ titleKey: "tires:store.errors.conflict" })
        } else if (status === 404) {
          void centers.refetch()
          setSelected(null)
          notify.error({ titleKey: "tires:store.errors.notFound" })
        } else if (status === 403) {
          notify.error({ titleKey: "tires:store.errors.forbidden" })
        } else {
          notify.error({ titleKey: "tires:store.errors.unexpected" })
        }
      },
    })
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{t("store.title", { serial })}</DialogTitle>
          <DialogDescription>
            {currentName
              ? t("store.currentLocation", { center: currentName })
              : t("store.description")}
          </DialogDescription>
        </DialogHeader>

        {centers.isPending ? (
          <div
            className={cn("flex flex-col gap-2", LIST_HEIGHT)}
            aria-busy="true"
          >
            {Array.from({ length: 5 }, (_, index) => (
              <Skeleton key={index} className="h-16 w-full rounded-2xl" />
            ))}
          </div>
        ) : centers.isError && !centers.data ? (
          <Empty className="border">
            <EmptyHeader>
              <EmptyMedia variant="icon">
                <WarehouseIcon />
              </EmptyMedia>
              <EmptyTitle>{t("store.error.title")}</EmptyTitle>
              <EmptyDescription>
                {t("store.error.description")}
              </EmptyDescription>
            </EmptyHeader>
            <Button
              type="button"
              variant="outline"
              onClick={() => void centers.refetch()}
            >
              {t("detail.error.retry")}
            </Button>
          </Empty>
        ) : options.length === 0 ? (
          <Empty className="border">
            <EmptyHeader>
              <EmptyMedia variant="icon">
                <WarehouseIcon />
              </EmptyMedia>
              <EmptyTitle>{t("store.empty.title")}</EmptyTitle>
              <EmptyDescription>
                {t("store.empty.description")}
              </EmptyDescription>
            </EmptyHeader>
          </Empty>
        ) : (
          <ScrollArea className={LIST_HEIGHT}>
            <div className="flex flex-col gap-2 pr-3">
              <RadioGroup
                aria-label={t("store.listLabel")}
                value={selected}
                onValueChange={(value) => setSelected(String(value))}
                className="gap-2"
              >
                {options.map((center) => {
                  const id = `store-center-${center.publicId}`
                  const isCurrent = center.publicId === currentPublicId
                  const address = center.domicilio
                    ? formatAddress(center.domicilio)
                    : null
                  return (
                    <label
                      key={center.publicId}
                      htmlFor={id}
                      className="flex h-16 cursor-pointer items-center gap-3 rounded-2xl border px-3 transition-colors hover:bg-muted/50 has-data-checked:border-primary has-data-checked:bg-primary/5 has-data-disabled:cursor-not-allowed has-data-disabled:opacity-60 has-data-disabled:hover:bg-transparent"
                    >
                      <RadioGroupItem
                        id={id}
                        value={center.publicId}
                        disabled={isCurrent || store.isPending}
                      />
                      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
                        <span className="truncate text-sm">
                          {center.nombre}
                        </span>
                        {address ? (
                          <span
                            className="truncate text-xs text-muted-foreground"
                            title={address}
                          >
                            {address}
                          </span>
                        ) : null}
                      </span>
                      <span className="flex shrink-0 flex-col items-end gap-1">
                        {isCurrent ? (
                          <Badge variant="secondary">
                            {t("store.current")}
                          </Badge>
                        ) : null}
                        <Badge variant="outline">
                          {t("store.stock", {
                            count: center.cantidadNeumaticosEnStock,
                          })}
                        </Badge>
                      </span>
                    </label>
                  )
                })}
              </RadioGroup>
              <LoadMore
                hasNextPage={centers.hasNextPage}
                isFetching={centers.isFetchingNextPage}
                isError={centers.isFetchNextPageError}
                errorMessage={t("store.loadMoreError")}
                onLoadMore={() => void centers.fetchNextPage()}
              />
            </div>
          </ScrollArea>
        )}

        <DialogFooter>
          <Button
            type="button"
            variant="outline"
            disabled={store.isPending}
            onClick={() => handleOpenChange(false)}
          >
            {t("store.cancel")}
          </Button>
          <Button
            type="button"
            disabled={!selected || store.isPending}
            onClick={confirm}
          >
            {store.isPending ? <Loader2Icon className="animate-spin" /> : null}
            {store.isPending
              ? t("store.submitting")
              : isInStock
                ? t("store.confirmMove")
                : t("store.confirm")}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
