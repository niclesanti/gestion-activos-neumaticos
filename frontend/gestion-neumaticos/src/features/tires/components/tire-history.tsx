import { format } from "date-fns"
import { enUS, es } from "date-fns/locale"
import { HistoryIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import { Alert, AlertDescription } from "@/components/ui/alert"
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
import { Spinner } from "@/components/ui/spinner"
import {
  Trace,
  TraceCollapsible,
  TraceCollapsibleContent,
  TraceCollapsibleTrigger,
  TraceDescription,
  TraceIcon,
  TraceLine,
  TraceTitle,
} from "@/components/ui/trace"
import type { TireEvent } from "@/features/tires/api/tires-api"
import { useTireHistory } from "@/features/tires/hooks/use-tire-history"
import { getTireEventType } from "@/features/tires/lib/tire-event-types"
import { getHttpStatus } from "@/lib/api/client"

/**
 * Historial de trazabilidad de un neumático (HU-33): línea de tiempo con los
 * eventos del más reciente al más antiguo, por tandas ("Mostrar más").
 */
export function TireHistory({ publicId }: { publicId: string }) {
  const { t } = useTranslation("tires")
  const {
    data,
    isPending,
    isError,
    error,
    refetch,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    isFetchNextPageError,
  } = useTireHistory(publicId)

  if (isPending) {
    return (
      <div className="flex flex-col gap-3" aria-busy="true">
        <Skeleton className="h-6 w-3/4 rounded-3xl" />
        <Skeleton className="h-6 w-2/3 rounded-3xl" />
        <Skeleton className="h-6 w-4/5 rounded-3xl" />
      </div>
    )
  }

  if (isError && !data) {
    const notFound = getHttpStatus(error) === 404
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <HistoryIcon />
          </EmptyMedia>
          <EmptyTitle>
            {notFound ? t("detail.notFound.title") : t("history.error.title")}
          </EmptyTitle>
          <EmptyDescription>
            {notFound
              ? t("detail.notFound.description")
              : t("history.error.description")}
          </EmptyDescription>
        </EmptyHeader>
        {notFound ? null : (
          <Button type="button" variant="outline" onClick={() => refetch()}>
            {t("detail.error.retry")}
          </Button>
        )}
      </Empty>
    )
  }

  const events = data.pages.flatMap((page) => page.content)

  if (events.length === 0) {
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <HistoryIcon />
          </EmptyMedia>
          <EmptyTitle>{t("history.empty.title")}</EmptyTitle>
          <EmptyDescription>{t("history.empty.description")}</EmptyDescription>
        </EmptyHeader>
      </Empty>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <Trace aria-label={t("history.listLabel")}>
        {events.map((event, index) => (
          <TireEventItem
            key={`${event.fecha}-${index}`}
            event={event}
            isLatest={index === 0}
          />
        ))}
      </Trace>
      {isFetchNextPageError ? (
        <Alert variant="destructive">
          <AlertDescription className="flex flex-wrap items-center justify-between gap-2">
            {t("history.loadMoreError")}
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => fetchNextPage()}
            >
              {t("detail.error.retry")}
            </Button>
          </AlertDescription>
        </Alert>
      ) : hasNextPage ? (
        <Button
          type="button"
          variant="outline"
          className="w-full"
          disabled={isFetchingNextPage}
          onClick={() => fetchNextPage()}
        >
          {isFetchingNextPage ? (
            <>
              <Spinner
                data-icon="inline-start"
                aria-label={t("history.loadingMore")}
              />
              {t("history.loadingMore")}
            </>
          ) : (
            t("history.loadMore")
          )}
        </Button>
      ) : null}
    </div>
  )
}

function TireEventItem({
  event,
  isLatest,
}: {
  event: TireEvent
  isLatest: boolean
}) {
  const { t, i18n } = useTranslation("tires")
  const locale = i18n.language.startsWith("en") ? enUS : es
  const type = getTireEventType(event.tipo)
  const date = new Date(event.fecha)
  const summary = type.summary(event)
  const rows = type
    .rows(event)
    .filter((row) => row.value !== null || row.required)
  const author = event.registradoPor
  const authorName = author
    ? (author.nombreApellido ??
      author.nombreUsuario ??
      t("history.unknownUser"))
    : t("history.unknownUser")

  return (
    <TraceCollapsible>
      <TraceCollapsibleTrigger>
        <TraceLine>
          <TraceIcon>
            <type.icon />
          </TraceIcon>
          <TraceTitle>
            {t(type.labelKey)}
            {summary ? ` · ${summary}` : null}
          </TraceTitle>
          <TraceDescription>{format(date, "P", { locale })}</TraceDescription>
          {isLatest ? (
            <Badge variant="secondary">{t("history.latest")}</Badge>
          ) : null}
        </TraceLine>
      </TraceCollapsibleTrigger>
      <TraceCollapsibleContent>
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1.5 text-sm">
          {rows.map((row) => (
            <DetailRow
              key={row.labelKey}
              label={t(row.labelKey)}
              value={row.value ?? t("detail.notRegistered")}
            />
          ))}
          {event.comentario ? (
            <DetailRow
              label={t("history.fields.comment")}
              value={event.comentario}
            />
          ) : null}
          <DetailRow
            label={t("history.fields.registeredBy")}
            value={authorName}
          />
          <DetailRow
            label={t("history.fields.date")}
            value={format(date, "PPp", { locale })}
          />
        </dl>
      </TraceCollapsibleContent>
    </TraceCollapsible>
  )
}

function DetailRow({ label, value }: { label: string; value: string }) {
  return (
    <>
      <dt>{label}</dt>
      <dd className="break-words whitespace-pre-line text-foreground">
        {value}
      </dd>
    </>
  )
}
