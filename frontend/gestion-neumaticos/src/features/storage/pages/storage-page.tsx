import * as React from "react"

import { WarehouseIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import { EmptyState } from "@/components/common/empty-state"
import { PageHeader } from "@/components/common/page-header"
import type { StorageCenter } from "@/features/storage/api/storage-api"
import { CenterStock } from "@/features/storage/components/center-stock"
import { StorageCenterList } from "@/features/storage/components/storage-center-list"
import { useStorageCenters } from "@/features/storage/hooks/use-storage-centers"
import type { RenderTireDetail } from "@/lib/tire-detail"

/**
 * Stock por centro de almacenamiento (HU-40), para cualquier nivel de acceso.
 * `renderTireDetail` es la ficha del neumático (HU-14): vive en el feature
 * `tires`, así que `router.tsx` la compone y la pasa.
 */
export function StoragePage({
  renderTireDetail,
}: {
  renderTireDetail: RenderTireDetail
}) {
  const { t } = useTranslation("storage")
  const [centersPage, setCentersPage] = React.useState(0)
  const [chosen, setChosen] = React.useState<StorageCenter | null>(null)
  const { data } = useStorageCenters(centersPage)
  const centers = data?.content ?? []
  // La versión fresca del centro elegido si está en la página visible (el
  // stock cambia); si no, la última conocida. Sin elección, el primero.
  const selected =
    (chosen && centers.find((c) => c.publicId === chosen.publicId)) ??
    chosen ??
    centers[0] ??
    null

  return (
    <div data-slot="storage-page" className="flex flex-col gap-6">
      <PageHeader title={t("title")} description={t("subtitle")} />
      {data?.page.totalElements === 0 ? (
        // Sin centros no hay stock que mostrar: un único aviso a todo el ancho
        // en lugar de una columna vacía y un panel en blanco.
        <EmptyState
          icon={WarehouseIcon}
          title={t("centers.empty.title")}
          description={t("centers.empty.description")}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-[minmax(0,22rem)_minmax(0,1fr)] lg:items-start">
          <StorageCenterList
            page={centersPage}
            selectedId={selected?.publicId ?? null}
            onPageChange={setCentersPage}
            onSelect={setChosen}
          />
          {selected ? (
            <CenterStock
              key={selected.publicId}
              center={selected}
              renderTireDetail={renderTireDetail}
            />
          ) : null}
        </div>
      )}
    </div>
  )
}
