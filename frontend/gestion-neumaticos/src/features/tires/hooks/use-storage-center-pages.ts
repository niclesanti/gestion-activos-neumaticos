import { useInfiniteQuery } from "@tanstack/react-query"

import { getStorageCentersPage } from "@/features/tires/api/storage-centers-api"

/**
 * Centros de almacenamiento por tandas, para elegir el destino de un ingreso.
 * Bajo `["tires"]`: el ingreso y el montaje invalidan esa clave y el stock de
 * cada centro se actualiza.
 */
export function useStorageCenterPages() {
  return useInfiniteQuery({
    queryKey: ["tires", "storage-center-pages"],
    queryFn: ({ pageParam }) => getStorageCentersPage(pageParam),
    initialPageParam: 0,
    getNextPageParam: ({ page }) =>
      page.number + 1 < page.totalPages ? page.number + 1 : undefined,
  })
}
