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
import type { TireDetail } from "@/features/tires/api/tires-api"
import { PagedOptionList } from "@/features/tires/components/paged-option-list"
import { useStorageCenterPages } from "@/features/tires/hooks/use-storage-center-pages"
import { useStoreTire } from "@/features/tires/hooks/use-store-tire"
import { flattenPages } from "@/features/tires/lib/flatten-pages"
import { getHttpStatus } from "@/lib/api/client"
import { notify } from "@/lib/toast"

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
  const options = flattenPages(centers.data)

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

        <PagedOptionList
          query={centers}
          options={options}
          value={selected}
          onValueChange={setSelected}
          disabled={store.isPending}
          currentPublicId={currentPublicId}
          currentLabel={t("store.current")}
          ariaLabel={t("store.listLabel")}
          idPrefix="store-center"
          listHeight={LIST_HEIGHT}
          skeletonCount={5}
          icon={WarehouseIcon}
          renderBadges={(center) => (
            <Badge variant="outline">
              {t("store.stock", { count: center.cantidadNeumaticosEnStock })}
            </Badge>
          )}
          errorTitle={t("store.error.title")}
          errorDescription={t("store.error.description")}
          emptyTitle={t("store.empty.title")}
          emptyDescription={t("store.empty.description")}
          loadMoreError={t("store.loadMoreError")}
        />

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
