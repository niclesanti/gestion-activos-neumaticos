import * as React from "react"

import { WrenchIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import { EmptyState } from "@/components/common/empty-state"
import { PageHeader } from "@/components/common/page-header"
import type { RepairService } from "@/features/repairs/api/repairs-api"
import { RepairServiceList } from "@/features/repairs/components/repair-service-list"
import { ServiceRepairLoad } from "@/features/repairs/components/service-repair-load"
import { useRepairServices } from "@/features/repairs/hooks/use-repair-services"
import type { RenderTireDetail } from "@/lib/tire-detail"

/**
 * Auditoría de los neumáticos entregados a cada servicio de reparación
 * (HU-37), para cualquier nivel de acceso. `renderTireDetail` es la ficha del
 * neumático (HU-14): vive en el feature `tires`, así que `router.tsx` la
 * compone y la pasa.
 */
export function RepairsPage({
  renderTireDetail,
}: {
  renderTireDetail: RenderTireDetail
}) {
  const { t } = useTranslation("repairs")
  const [servicesPage, setServicesPage] = React.useState(0)
  const [chosen, setChosen] = React.useState<RepairService | null>(null)
  const { data } = useRepairServices(servicesPage)
  const services = data?.content ?? []
  // La versión fresca del servicio elegido si está en la página visible (la
  // carga cambia); si no, la última conocida. Sin elección, el primero.
  const selected =
    (chosen && services.find((s) => s.publicId === chosen.publicId)) ??
    chosen ??
    services[0] ??
    null

  return (
    <div data-slot="repairs-page" className="flex flex-col gap-6">
      <PageHeader title={t("title")} description={t("subtitle")} />
      {data?.page.totalElements === 0 ? (
        // Sin servicios no hay nada que auditar: un único aviso a todo el
        // ancho en lugar de una columna vacía y un panel en blanco.
        <EmptyState
          icon={WrenchIcon}
          title={t("services.empty.title")}
          description={t("services.empty.description")}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-[minmax(0,22rem)_minmax(0,1fr)] lg:items-start">
          <RepairServiceList
            page={servicesPage}
            selectedId={selected?.publicId ?? null}
            onPageChange={setServicesPage}
            onSelect={setChosen}
          />
          {selected ? (
            <ServiceRepairLoad
              key={selected.publicId}
              service={selected}
              renderTireDetail={renderTireDetail}
            />
          ) : null}
        </div>
      )}
    </div>
  )
}
