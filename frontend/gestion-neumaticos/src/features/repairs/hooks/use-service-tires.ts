import { keepPreviousData, useQuery } from "@tanstack/react-query"

import {
  getServiceTires,
  type RepairTireSort,
} from "@/features/repairs/api/repairs-api"

/** Neumáticos en reparación de un servicio, paginados y ordenados. */
export function useServiceTires(
  servicePublicId: string,
  page: number,
  sort: RepairTireSort
) {
  return useQuery({
    queryKey: [
      "tires",
      "repairs",
      "tires",
      servicePublicId,
      page,
      sort.field,
      sort.direction,
    ],
    queryFn: () => getServiceTires(servicePublicId, page, sort),
    placeholderData: keepPreviousData,
  })
}
