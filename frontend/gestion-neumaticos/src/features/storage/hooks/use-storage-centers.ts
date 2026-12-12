import { keepPreviousData, useQuery } from "@tanstack/react-query"

import { getStorageCenters } from "@/features/storage/api/storage-api"

/**
 * Centros de almacenamiento paginados, con su stock. Bajo `["tires"]`: toda
 * operación sobre un neumático (alta, ingreso a un centro, montaje,
 * desmontaje) invalida esa clave y el stock se actualiza solo.
 */
export function useStorageCenters(page: number) {
  return useQuery({
    queryKey: ["tires", "storage", "centers", page],
    queryFn: () => getStorageCenters(page),
    placeholderData: keepPreviousData,
  })
}
