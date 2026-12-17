import {
  useInfiniteQuery,
  type InfiniteData,
  type QueryClient,
} from "@tanstack/react-query"

import { getTireHistory, type TireEvent } from "@/features/tires/api/tires-api"
import type { Page } from "@/lib/api/page"

export function tireHistoryKey(publicId: string) {
  return ["tires", "history", publicId]
}

/**
 * Historial de un neumático por tandas (más recientes primero): cada
 * `fetchNextPage` trae la página siguiente mientras el backend diga que hay más.
 */
export function useTireHistory(publicId: string) {
  return useInfiniteQuery({
    queryKey: tireHistoryKey(publicId),
    queryFn: ({ pageParam }) => getTireHistory(publicId, pageParam),
    initialPageParam: 0,
    getNextPageParam: ({ page }) =>
      page.number + 1 < page.totalPages ? page.number + 1 : undefined,
    retry: false,
  })
}

/** Total de eventos del historial en caché; undefined si nunca se cargó. */
export function countHistoryEvents(queryClient: QueryClient, publicId: string) {
  return queryClient.getQueryData<InfiniteData<Page<TireEvent>>>(
    tireHistoryKey(publicId)
  )?.pages[0]?.page.totalElements
}

/**
 * El backend graba los eventos del historial después de responder (listener
 * asíncrono), así que el primer refetch puede llegar antes. Se vuelve a pedir
 * unas pocas veces hasta que aparezca el nuevo. Sin historial cargado no hace
 * nada: se pedirá entero al abrir la pestaña.
 */
export async function waitForNewHistoryEvent(
  queryClient: QueryClient,
  publicId: string,
  previousEvents: number | undefined
) {
  if (previousEvents === undefined) return
  for (const delayMs of [500, 1500, 3000]) {
    if ((countHistoryEvents(queryClient, publicId) ?? 0) > previousEvents) {
      return
    }
    await new Promise((resolve) => setTimeout(resolve, delayMs))
    await queryClient.invalidateQueries({ queryKey: tireHistoryKey(publicId) })
  }
}
