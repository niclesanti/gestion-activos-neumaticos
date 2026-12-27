import { keepPreviousData, useQuery } from "@tanstack/react-query"

import { getRepairServices } from "@/features/repairs/api/repairs-api"

/**
 * Servicios de reparación paginados, con su carga. Bajo `["tires"]`: enviar
 * un neumático a reparación o reingresarlo invalida esa clave y la auditoría
 * se actualiza sola.
 */
export function useRepairServices(page: number) {
  return useQuery({
    queryKey: ["tires", "repairs", "services", page],
    queryFn: () => getRepairServices(page),
    placeholderData: keepPreviousData,
  })
}
