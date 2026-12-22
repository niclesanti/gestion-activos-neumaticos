import * as React from "react"

import { format, formatDistanceToNow } from "date-fns"
import { enUS, es } from "date-fns/locale"
import {
  EllipsisIcon,
  FlameIcon,
  LayersIcon,
  RecycleIcon,
  WrenchIcon,
  type LucideIcon,
} from "lucide-react"
import { useTranslation } from "react-i18next"

import { SortableTableHead } from "@/components/common/sortable-table-head"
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
import { Skeleton } from "@/components/ui/skeleton"
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@/components/ui/tooltip"
import type {
  RepairService,
  RepairTireSort,
  RepairTireSortField,
  RepairType,
} from "@/features/repairs/api/repairs-api"
import { useServiceTires } from "@/features/repairs/hooks/use-service-tires"
import { formatAddress } from "@/lib/address"
import type { RenderTireDetail } from "@/lib/tire-detail"
import { cn } from "@/lib/utils"

const REPAIR_TYPE_ICONS: Record<RepairType, LucideIcon> = {
  HOMBROS: LayersIcon,
  RECAPADO: RecycleIcon,
  VULCANIZADO: FlameIcon,
  OTROS: EllipsisIcon,
}

const DEFAULT_SORT: RepairTireSort = { field: "numeroSerie", direction: "asc" }

/**
 * Neumáticos en reparación de un servicio (HU-37): cantidad total y detalle
 * paginado (serie, marca, estado, tipo de reparación y fecha del envío), que
 * se puede ordenar por serie o por fecha de envío. Cada fila abre la ficha
 * del neumático, que compone `router.tsx`. Montado con `key` por servicio:
 * cambiar de servicio vuelve a la primera página y al orden por defecto.
 */
export function ServiceRepairLoad({
  service,
  renderTireDetail,
}: {
  service: RepairService
  renderTireDetail: RenderTireDetail
}) {
  const { t, i18n } = useTranslation(["repairs", "tires"])
  const locale = i18n.language.startsWith("en") ? enUS : es
  const [page, setPage] = React.useState(0)
  const [sort, setSort] = React.useState<RepairTireSort>(DEFAULT_SORT)
  const [selected, setSelected] = React.useState<{
    publicId: string
    serialNumber: string | null
  } | null>(null)
  const { data, isPending, isError, isFetching, refetch } = useServiceTires(
    service.publicId,
    page,
    sort
  )
  const tires = data?.content ?? []
  const pageInfo = data?.page
  const columnCount = 5

  function toggleSort(field: RepairTireSortField) {
    setSort((current) => ({
      field,
      direction:
        current.field === field && current.direction === "asc" ? "desc" : "asc",
    }))
    setPage(0)
  }

  return (
    <section
      data-slot="service-repair-load"
      aria-labelledby="service-repair-title"
      className="flex min-w-0 flex-col gap-4 sm:rounded-3xl sm:border sm:bg-muted/30 sm:p-6"
    >
      <header className="flex items-start justify-between gap-4">
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <h2
            id="service-repair-title"
            className="truncate text-lg font-medium"
          >
            {service.nombre}
          </h2>
          <p className="text-sm text-muted-foreground">
            {service.domicilio
              ? formatAddress(service.domicilio)
              : t("services.noAddress")}
          </p>
        </div>
        <div
          className="flex shrink-0 flex-col items-end text-right"
          aria-live="polite"
        >
          {pageInfo ? (
            <>
              <span className="text-3xl font-semibold tabular-nums">
                {pageInfo.totalElements}
              </span>
              <span className="text-sm text-muted-foreground">
                {t("load.total", { count: pageInfo.totalElements })}
              </span>
            </>
          ) : isPending ? (
            <Skeleton className="h-12 w-24" />
          ) : null}
        </div>
      </header>

      {isError ? (
        <Empty className="border bg-background">
          <EmptyHeader>
            <EmptyTitle>{t("load.error.title")}</EmptyTitle>
            <EmptyDescription>{t("load.error.description")}</EmptyDescription>
          </EmptyHeader>
          <Button type="button" variant="outline" onClick={() => refetch()}>
            {t("load.error.retry")}
          </Button>
        </Empty>
      ) : !isPending && tires.length === 0 ? (
        <Empty className="border bg-background">
          <EmptyHeader>
            <EmptyMedia variant="icon">
              <WrenchIcon />
            </EmptyMedia>
            <EmptyTitle>{t("load.empty.title")}</EmptyTitle>
            <EmptyDescription>{t("load.empty.description")}</EmptyDescription>
          </EmptyHeader>
        </Empty>
      ) : (
        <div
          className={cn(
            "rounded-xl border bg-background transition-opacity",
            isFetching && !isPending && "opacity-70"
          )}
          aria-busy={isFetching}
        >
          <Table>
            <TableHeader>
              <TableRow>
                <SortableTableHead
                  field="numeroSerie"
                  label={t("load.columns.serialNumber")}
                  activeField={sort.field}
                  direction={sort.direction}
                  onToggle={toggleSort}
                />
                <TableHead>{t("load.columns.brand")}</TableHead>
                <TableHead>{t("load.columns.status")}</TableHead>
                <TableHead>{t("load.columns.repairType")}</TableHead>
                <SortableTableHead
                  field="fechaEnvio"
                  label={t("load.columns.sentAt")}
                  activeField={sort.field}
                  direction={sort.direction}
                  onToggle={toggleSort}
                />
              </TableRow>
            </TableHeader>
            <TableBody>
              {isPending
                ? Array.from({ length: 5 }, (_, index) => (
                    <TableRow key={index}>
                      {Array.from({ length: columnCount }, (_, cell) => (
                        <TableCell key={cell}>
                          <Skeleton className="h-5 w-full max-w-40" />
                        </TableCell>
                      ))}
                    </TableRow>
                  ))
                : tires.map((tire) => {
                    const TypeIcon = tire.tipoReparacion
                      ? REPAIR_TYPE_ICONS[tire.tipoReparacion]
                      : null
                    const sentAt = tire.fechaEnvio
                      ? new Date(tire.fechaEnvio)
                      : null
                    return (
                      <TableRow
                        key={tire.publicId}
                        className="cursor-pointer"
                        onClick={() =>
                          setSelected({
                            publicId: tire.publicId,
                            serialNumber: tire.numeroSerie,
                          })
                        }
                      >
                        <TableCell className="font-medium">
                          {/* El clic llega a la fila; el botón da el foco y el
                              rol a teclado y lectores de pantalla. */}
                          <button
                            type="button"
                            className="rounded-sm underline-offset-4 outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
                            aria-label={t("load.openDetail", {
                              serial:
                                tire.numeroSerie ?? t("load.noSerialNumber"),
                            })}
                          >
                            {tire.numeroSerie ?? (
                              <span className="font-normal text-muted-foreground">
                                {t("load.noSerialNumber")}
                              </span>
                            )}
                          </button>
                        </TableCell>
                        <TableCell>{tire.marca}</TableCell>
                        <TableCell>
                          <Badge variant="outline">
                            {t(`tires:status.${tire.estadoActual}`)}
                          </Badge>
                        </TableCell>
                        <TableCell>
                          {tire.tipoReparacion && TypeIcon ? (
                            <Badge variant="secondary">
                              <TypeIcon data-icon="inline-start" />
                              {t(`tires:repair.types.${tire.tipoReparacion}`)}
                            </Badge>
                          ) : (
                            <NotRecorded label={t("load.notRecorded")} />
                          )}
                        </TableCell>
                        <TableCell>
                          {sentAt ? (
                            <Tooltip>
                              <TooltipTrigger
                                render={<span tabIndex={0} />}
                                className="flex flex-col rounded-sm outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
                              >
                                <span>{format(sentAt, "P", { locale })}</span>
                                <span className="text-xs text-muted-foreground">
                                  {formatDistanceToNow(sentAt, {
                                    addSuffix: true,
                                    locale,
                                  })}
                                </span>
                              </TooltipTrigger>
                              <TooltipContent>
                                {format(sentAt, "PPp", { locale })}
                              </TooltipContent>
                            </Tooltip>
                          ) : (
                            <NotRecorded label={t("load.notRecorded")} />
                          )}
                        </TableCell>
                      </TableRow>
                    )
                  })}
            </TableBody>
          </Table>
        </div>
      )}

      {pageInfo ? (
        <TablePagination
          page={pageInfo.number}
          totalPages={pageInfo.totalPages}
          totalElements={pageInfo.totalElements}
          summary={t("load.pagination.summary", {
            count: pageInfo.totalElements,
            page: pageInfo.number + 1,
            pages: pageInfo.totalPages,
          })}
          onPageChange={setPage}
        />
      ) : null}

      {renderTireDetail({
        publicId: selected?.publicId ?? null,
        serialNumber: selected?.serialNumber ?? null,
        onClose: () => setSelected(null),
      })}
    </section>
  )
}

/** Envío cuyo evento del historial todavía no se registró (es asíncrono). */
function NotRecorded({ label }: { label: string }) {
  return (
    <span className="text-muted-foreground" aria-label={label} title={label}>
      —
    </span>
  )
}
