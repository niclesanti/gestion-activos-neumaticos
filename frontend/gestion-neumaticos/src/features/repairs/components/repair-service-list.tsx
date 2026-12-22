import { WrenchIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import { TablePagination } from "@/components/common/table-pagination"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty"
import { ScrollArea } from "@/components/ui/scroll-area"
import { Skeleton } from "@/components/ui/skeleton"
import type { RepairService } from "@/features/repairs/api/repairs-api"
import { useRepairServices } from "@/features/repairs/hooks/use-repair-services"
import { formatAddress } from "@/lib/address"
import { cn } from "@/lib/utils"

/**
 * En mobile, una tira horizontal (el detalle queda a la vista debajo); desde
 * `lg`, una columna de unas 5 tarjetas. El scroll lo da `ScrollArea`, que
 * solo muestra la barra del eje que desborda; el padding deja lugar a la barra.
 */
const LIST_LAYOUT = "flex gap-2 pb-3 lg:flex-col lg:pr-3 lg:pb-0"
const LIST_HEIGHT = "lg:*:data-[slot=scroll-area-viewport]:max-h-[21.5rem]"
const ITEM_SIZE = "w-64 shrink-0 lg:w-full"

/**
 * Servicios de reparación activos, paginados, con la cantidad de neumáticos
 * en reparación de cada uno (HU-37). Elegir uno muestra su detalle.
 */
export function RepairServiceList({
  page,
  selectedId,
  onPageChange,
  onSelect,
}: {
  page: number
  selectedId: string | null
  onPageChange: (page: number) => void
  onSelect: (service: RepairService) => void
}) {
  const { t } = useTranslation("repairs")
  const { data, isPending, isError, isFetching, refetch } =
    useRepairServices(page)
  const services = data?.content ?? []
  const pageInfo = data?.page

  return (
    <section
      data-slot="repair-service-list"
      aria-labelledby="repair-services-title"
      className="flex min-w-0 flex-col gap-3"
    >
      <h2 id="repair-services-title" className="text-sm font-medium">
        {t("services.title")}
      </h2>

      {isError ? (
        <Empty className="border">
          <EmptyHeader>
            <EmptyTitle>{t("services.error.title")}</EmptyTitle>
            <EmptyDescription>
              {t("services.error.description")}
            </EmptyDescription>
          </EmptyHeader>
          <Button type="button" variant="outline" onClick={() => refetch()}>
            {t("services.error.retry")}
          </Button>
        </Empty>
      ) : isPending ? (
        <div className={cn(LIST_LAYOUT, "overflow-hidden")} aria-busy="true">
          {Array.from({ length: 5 }, (_, index) => (
            <Skeleton
              key={index}
              className={cn(ITEM_SIZE, "h-16 rounded-2xl")}
            />
          ))}
        </div>
      ) : services.length === 0 ? (
        <Empty className="border">
          <EmptyHeader>
            <EmptyMedia variant="icon">
              <WrenchIcon />
            </EmptyMedia>
            <EmptyTitle>{t("services.empty.title")}</EmptyTitle>
            <EmptyDescription>
              {t("services.empty.description")}
            </EmptyDescription>
          </EmptyHeader>
        </Empty>
      ) : (
        <ScrollArea orientation="both" className={LIST_HEIGHT}>
          <ul
            className={cn(
              LIST_LAYOUT,
              "transition-opacity",
              isFetching && "opacity-70"
            )}
            aria-busy={isFetching}
          >
            {services.map((service) => {
              const selected = service.publicId === selectedId
              return (
                <li key={service.publicId} className={ITEM_SIZE}>
                  <button
                    type="button"
                    aria-pressed={selected}
                    onClick={() => onSelect(service)}
                    className={cn(
                      "flex size-full items-center gap-3 rounded-2xl border px-4 py-3 text-left transition-colors outline-none hover:bg-muted/50 focus-visible:ring-3 focus-visible:ring-ring/50",
                      selected && "border-primary bg-muted/50"
                    )}
                  >
                    <WrenchIcon className="size-4 shrink-0 text-muted-foreground" />
                    <span className="flex min-w-0 flex-1 flex-col">
                      <span className="truncate text-sm font-medium">
                        {service.nombre}
                      </span>
                      <span className="truncate text-xs text-muted-foreground">
                        {service.domicilio
                          ? formatAddress(service.domicilio)
                          : t("services.noAddress")}
                      </span>
                    </span>
                    <Badge variant={selected ? "default" : "secondary"}>
                      {t("services.repairCount", {
                        count: service.cantidadNeumaticosEnReparacion,
                      })}
                    </Badge>
                  </button>
                </li>
              )
            })}
          </ul>
        </ScrollArea>
      )}

      {pageInfo ? (
        <TablePagination
          page={pageInfo.number}
          totalPages={pageInfo.totalPages}
          totalElements={pageInfo.totalElements}
          summary={t("services.pagination.summary", {
            count: pageInfo.totalElements,
            page: pageInfo.number + 1,
            pages: pageInfo.totalPages,
          })}
          onPageChange={onPageChange}
        />
      ) : null}
    </section>
  )
}
