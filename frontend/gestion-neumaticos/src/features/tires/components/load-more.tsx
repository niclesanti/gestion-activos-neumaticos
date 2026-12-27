import { useTranslation } from "react-i18next"

import { Alert, AlertDescription } from "@/components/ui/alert"
import { Button } from "@/components/ui/button"
import { Spinner } from "@/components/ui/spinner"

/**
 * Pie de un listado por tandas: "Mostrar más" mientras quede otra página y, si
 * esa página falla, un aviso con reintento (lo ya cargado se conserva).
 */
export function LoadMore({
  hasNextPage,
  isFetching,
  isError,
  errorMessage,
  onLoadMore,
}: {
  hasNextPage: boolean
  isFetching: boolean
  isError: boolean
  errorMessage: string
  onLoadMore: () => void
}) {
  const { t } = useTranslation("tires")

  if (isError) {
    return (
      <Alert variant="destructive">
        <AlertDescription className="flex flex-wrap items-center justify-between gap-2">
          {errorMessage}
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={onLoadMore}
          >
            {t("detail.error.retry")}
          </Button>
        </AlertDescription>
      </Alert>
    )
  }

  if (!hasNextPage) return null

  return (
    <Button
      type="button"
      variant="outline"
      className="w-full shrink-0"
      disabled={isFetching}
      onClick={onLoadMore}
    >
      {isFetching ? (
        <>
          <Spinner
            data-icon="inline-start"
            aria-label={t("loadMore.loading")}
          />
          {t("loadMore.loading")}
        </>
      ) : (
        t("loadMore.button")
      )}
    </Button>
  )
}
