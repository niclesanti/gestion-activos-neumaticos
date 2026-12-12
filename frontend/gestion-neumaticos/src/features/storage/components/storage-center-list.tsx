import { WarehouseIcon } from "lucide-react"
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
import type { StorageCenter } from "@/features/storage/api/storage-api"
import { useStorageCenters } from "@/features/storage/hooks/use-storage-centers"
import { formatAddress } from "@/lib/address"
import { cn } from "@/lib/utils"

/**
 * En mobile, una tira horizontal (el stock queda a la vista debajo); desde
 * `lg`, una columna de unas 5 tarjetas. El scroll lo da `ScrollArea`, que
 * solo muestra la barra del eje que desborda; el padding deja lugar a la barra.
 */
const LIST_LAYOUT = "flex gap-2 pb-3 lg:flex-col lg:pr-3 lg:pb-0"
const LIST_HEIGHT = "lg:*:data-[slot=scroll-area-viewport]:max-h-[21.5rem]"
const ITEM_SIZE = "w-64 shrink-0 lg:w-full"

/**
 * Centros de almacenamiento activos, paginados, con la cantidad de neumáticos
 * en stock de cada uno (HU-40). Elegir uno muestra su stock.
 */
export function StorageCenterList({
  page,
  selectedId,
  onPageChange,
  onSelect,
}: {
  page: number
  selectedId: string | null
  onPageChange: (page: number) => void
  onSelect: (center: StorageCenter) => void
}) {
  const { t } = useTranslation("storage")
  const { data, isPending, isError, isFetching, refetch } =
    useStorageCenters(page)
  const centers = data?.content ?? []
  const pageInfo = data?.page

  return (
    <section
      data-slot="storage-center-list"
      aria-labelledby="storage-centers-title"
      className="flex min-w-0 flex-col gap-3"
    >
      <h2 id="storage-centers-title" className="text-sm font-medium">
        {t("centers.title")}
      </h2>

      {isError ? (
        <Empty className="border">
          <EmptyHeader>
            <EmptyTitle>{t("centers.error.title")}</EmptyTitle>
            <EmptyDescription>
              {t("centers.error.description")}
            </EmptyDescription>
          </EmptyHeader>
          <Button type="button" variant="outline" onClick={() => refetch()}>
            {t("centers.error.retry")}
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
      ) : centers.length === 0 ? (
        <Empty className="border">
          <EmptyHeader>
            <EmptyMedia variant="icon">
              <WarehouseIcon />
            </EmptyMedia>
            <EmptyTitle>{t("centers.empty.title")}</EmptyTitle>
            <EmptyDescription>
              {t("centers.empty.description")}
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
            {centers.map((center) => {
              const selected = center.publicId === selectedId
              return (
                <li key={center.publicId} className={ITEM_SIZE}>
                  <button
                    type="button"
                    aria-pressed={selected}
                    onClick={() => onSelect(center)}
                    className={cn(
                      "flex size-full items-center gap-3 rounded-2xl border px-4 py-3 text-left transition-colors outline-none hover:bg-muted/50 focus-visible:ring-3 focus-visible:ring-ring/50",
                      selected && "border-primary bg-muted/50"
                    )}
                  >
                    <WarehouseIcon className="size-4 shrink-0 text-muted-foreground" />
                    <span className="flex min-w-0 flex-1 flex-col">
                      <span className="truncate text-sm font-medium">
                        {center.nombre}
                      </span>
                      <span className="truncate text-xs text-muted-foreground">
                        {center.domicilio
                          ? formatAddress(center.domicilio)
                          : t("centers.noAddress")}
                      </span>
                    </span>
                    <Badge variant={selected ? "default" : "secondary"}>
                      {t("centers.stockCount", {
                        count: center.cantidadNeumaticosEnStock,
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
          summary={t("centers.pagination.summary", {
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
