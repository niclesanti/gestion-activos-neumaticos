import * as React from "react"

import { CircleDotIcon } from "lucide-react"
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
import { Skeleton } from "@/components/ui/skeleton"
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"
import type { StorageCenter } from "@/features/storage/api/storage-api"
import { useCenterStock } from "@/features/storage/hooks/use-center-stock"
import { formatAddress } from "@/lib/address"
import type { RenderTireDetail } from "@/lib/tire-detail"
import { cn } from "@/lib/utils"

/**
 * Stock de un centro (HU-40): cantidad total de neumáticos en stock y su
 * detalle paginado (número de serie, marca, estado). Cada fila abre la ficha
 * del neumático, que compone `router.tsx`. Montado con `key` por centro:
 * cambiar de centro vuelve a la primera página.
 */
export function CenterStock({
  center,
  renderTireDetail,
}: {
  center: StorageCenter
  renderTireDetail: RenderTireDetail
}) {
  const { t } = useTranslation(["storage", "tires"])
  const [page, setPage] = React.useState(0)
  const [selected, setSelected] = React.useState<{
    publicId: string
    serialNumber: string | null
  } | null>(null)
  const { data, isPending, isError, isFetching, refetch } = useCenterStock(
    center.publicId,
    page
  )
  const tires = data?.content ?? []
  const pageInfo = data?.page
  const columnCount = 3

  return (
    <section
      data-slot="center-stock"
      aria-labelledby="center-stock-title"
      className="flex min-w-0 flex-col gap-4 sm:rounded-3xl sm:border sm:bg-muted/30 sm:p-6"
    >
      <header className="flex items-start justify-between gap-4">
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <h2 id="center-stock-title" className="truncate text-lg font-medium">
            {center.nombre}
          </h2>
          <p className="text-sm text-muted-foreground">
            {center.domicilio
              ? formatAddress(center.domicilio)
              : t("centers.noAddress")}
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
                {t("stock.total", { count: pageInfo.totalElements })}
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
            <EmptyTitle>{t("stock.error.title")}</EmptyTitle>
            <EmptyDescription>{t("stock.error.description")}</EmptyDescription>
          </EmptyHeader>
          <Button type="button" variant="outline" onClick={() => refetch()}>
            {t("stock.error.retry")}
          </Button>
        </Empty>
      ) : !isPending && tires.length === 0 ? (
        <Empty className="border bg-background">
          <EmptyHeader>
            <EmptyMedia variant="icon">
              <CircleDotIcon />
            </EmptyMedia>
            <EmptyTitle>{t("stock.empty.title")}</EmptyTitle>
            <EmptyDescription>{t("stock.empty.description")}</EmptyDescription>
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
                <TableHead>{t("stock.columns.serialNumber")}</TableHead>
                <TableHead>{t("stock.columns.brand")}</TableHead>
                <TableHead>{t("stock.columns.status")}</TableHead>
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
                : tires.map((tire) => (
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
                          aria-label={t("stock.openDetail", {
                            serial:
                              tire.numeroSerie ?? t("stock.noSerialNumber"),
                          })}
                        >
                          {tire.numeroSerie ?? (
                            <span className="font-normal text-muted-foreground">
                              {t("stock.noSerialNumber")}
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
                    </TableRow>
                  ))}
            </TableBody>
          </Table>
        </div>
      )}

      {pageInfo ? (
        <TablePagination
          page={pageInfo.number}
          totalPages={pageInfo.totalPages}
          totalElements={pageInfo.totalElements}
          summary={t("stock.pagination.summary", {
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
