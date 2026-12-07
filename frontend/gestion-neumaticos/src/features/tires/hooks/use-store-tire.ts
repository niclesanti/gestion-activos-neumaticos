import { useMutation, useQueryClient } from "@tanstack/react-query"

import { storeTire } from "@/features/tires/api/tires-api"

/**
 * Ingresa un neumático a un centro de almacenamiento. Al terminar guarda la
 * ficha devuelta y refresca `["tires"]`: el listado y el stock de cada centro
 * cambiaron.
 */
export function useStoreTire(tirePublicId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (centerPublicId: string) =>
      storeTire(tirePublicId, centerPublicId),
    onSuccess: async (tire) => {
      queryClient.setQueryData(["tires", "detail", tirePublicId], tire)
      await queryClient.invalidateQueries({ queryKey: ["tires"] })
    },
  })
}
