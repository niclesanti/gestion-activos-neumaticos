import { useInfiniteQuery } from "@tanstack/react-query"

import { getTireHistory } from "@/features/tires/api/tires-api"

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
