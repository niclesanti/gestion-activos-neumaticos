import type { ReactNode } from "react"

import type {
  InfiniteData,
  UseInfiniteQueryResult,
} from "@tanstack/react-query"
import type { LucideIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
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
import { LoadMore } from "@/features/tires/components/load-more"
import type { PagedOption } from "@/features/tires/lib/flatten-pages"
import { formatAddress } from "@/lib/address"
import type { Page } from "@/lib/api/page"
import { cn } from "@/lib/utils"

/** Lo que el listado necesita de una consulta infinita (`useInfiniteQuery`). */
type PagedQuery<T> = Pick<
  UseInfiniteQueryResult<InfiniteData<Page<T>>>,
  | "data"
  | "isPending"
  | "isError"
  | "hasNextPage"
  | "isFetchingNextPage"
  | "isFetchNextPageError"
  | "refetch"
  | "fetchNextPage"
>

/**
 * Destinos de una acción de la ficha (ingreso a un centro, envío a un servicio
 * de reparación) como tarjetas elegibles, cargadas por tandas con "Mostrar
 * más": estados de carga, error y vacío, nombre y domicilio de cada opción y
 * la opción actual deshabilitada (se compara por identificador).
 */
export function PagedOptionList<T extends PagedOption>({
  query,
  options,
  value,
  onValueChange,
  disabled,
  currentPublicId,
  currentLabel,
  ariaLabel,
  idPrefix,
  listHeight,
  skeletonCount,
  icon: Icon,
  renderBadges,
  errorTitle,
  errorDescription,
  emptyTitle,
  emptyDescription,
  loadMoreError,
}: {
  query: PagedQuery<T>
  /** Las opciones ya aplanadas (`flattenPages`): el padre también las consulta. */
  options: T[]
  value: string | null
  onValueChange: (publicId: string) => void
  disabled: boolean
  /** Opción donde el neumático ya está: se marca cuando aparece y no se elige. */
  currentPublicId?: string | null
  currentLabel?: string
  ariaLabel: string
  idPrefix: string
  /** Clase de alto de la lista (cantidad de tarjetas visibles). */
  listHeight: string
  skeletonCount: number
  icon: LucideIcon
  renderBadges: (option: T) => ReactNode
  errorTitle: string
  errorDescription: string
  emptyTitle: string
  emptyDescription: string
  loadMoreError: string
}) {
  const { t } = useTranslation("tires")

  if (query.isPending) {
    return (
      <div className={cn("flex flex-col gap-2", listHeight)} aria-busy="true">
        {Array.from({ length: skeletonCount }, (_, index) => (
          <Skeleton key={index} className="h-16 w-full rounded-2xl" />
        ))}
      </div>
    )
  }

  if (query.isError && !query.data) {
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <Icon />
          </EmptyMedia>
          <EmptyTitle>{errorTitle}</EmptyTitle>
          <EmptyDescription>{errorDescription}</EmptyDescription>
        </EmptyHeader>
        <Button
          type="button"
          variant="outline"
          onClick={() => void query.refetch()}
        >
          {t("detail.error.retry")}
        </Button>
      </Empty>
    )
  }

  if (options.length === 0) {
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <Icon />
          </EmptyMedia>
          <EmptyTitle>{emptyTitle}</EmptyTitle>
          <EmptyDescription>{emptyDescription}</EmptyDescription>
        </EmptyHeader>
      </Empty>
    )
  }

  return (
    <ScrollArea className={listHeight}>
      <div className="flex flex-col gap-2 pr-3">
        <RadioGroup
          aria-label={ariaLabel}
          value={value}
          onValueChange={(next) => onValueChange(String(next))}
          className="gap-2"
        >
          {options.map((option) => {
            const id = `${idPrefix}-${option.publicId}`
            const isCurrent = option.publicId === currentPublicId
            const address = option.domicilio
              ? formatAddress(option.domicilio)
              : null
            return (
              <label
                key={option.publicId}
                htmlFor={id}
                className="flex h-16 min-w-0 cursor-pointer items-center gap-3 rounded-2xl border px-3 transition-colors hover:bg-muted/50 has-data-checked:border-primary has-data-checked:bg-primary/5 has-data-disabled:cursor-not-allowed has-data-disabled:opacity-60 has-data-disabled:hover:bg-transparent"
              >
                <RadioGroupItem
                  id={id}
                  value={option.publicId}
                  disabled={isCurrent || disabled}
                />
                <span className="flex min-w-0 flex-1 flex-col gap-0.5">
                  <span className="truncate text-sm">{option.nombre}</span>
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
                    <Badge variant="secondary">{currentLabel}</Badge>
                  ) : null}
                  {renderBadges(option)}
                </span>
              </label>
            )
          })}
        </RadioGroup>
        <LoadMore
          hasNextPage={query.hasNextPage}
          isFetching={query.isFetchingNextPage}
          isError={query.isFetchNextPageError}
          errorMessage={loadMoreError}
          onLoadMore={() => void query.fetchNextPage()}
        />
      </div>
    </ScrollArea>
  )
}
