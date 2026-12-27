import { useInfiniteQuery } from "@tanstack/react-query"

import { getRepairServicesPage } from "@/features/tires/api/repair-services-api"

/**
 * Servicios de reparación por tandas, para elegir el destino de un envío. Bajo
 * `["tires"]`: el envío invalida esa clave y la carga de cada servicio se
 * actualiza.
 */
export function useRepairServicePages() {
  return useInfiniteQuery({
    queryKey: ["tires", "repair-service-pages"],
    queryFn: ({ pageParam }) => getRepairServicesPage(pageParam),
    initialPageParam: 0,
    getNextPageParam: ({ page }) =>
      page.number + 1 < page.totalPages ? page.number + 1 : undefined,
  })
}
