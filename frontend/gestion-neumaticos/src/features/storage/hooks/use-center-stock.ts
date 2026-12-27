import { keepPreviousData, useQuery } from "@tanstack/react-query"

import { getCenterStock } from "@/features/storage/api/storage-api"

/**
 * Neumáticos en stock de un centro, paginados. Bajo `["tires"]` por la misma
 * razón que `useStorageCenters`: el stock refleja cada operación al instante.
 */
export function useCenterStock(centerPublicId: string, page: number) {
  return useQuery({
    queryKey: ["tires", "storage", "stock", centerPublicId, page],
    queryFn: () => getCenterStock(centerPublicId, page),
    placeholderData: keepPreviousData,
  })
}
