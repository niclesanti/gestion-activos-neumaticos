import { useMutation, useQueryClient } from "@tanstack/react-query"

import { storeTire } from "@/features/tires/api/tires-api"
import {
  countHistoryEvents,
  waitForNewHistoryEvent,
} from "@/features/tires/hooks/use-tire-history"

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
    onMutate: () => ({
      previousEvents: countHistoryEvents(queryClient, tirePublicId),
    }),
    onSuccess: async (tire, _centerPublicId, { previousEvents }) => {
      queryClient.setQueryData(["tires", "detail", tirePublicId], tire)
      await queryClient.invalidateQueries({ queryKey: ["tires"] })
      // Sin `await`: no demora el aviso de éxito ni el cierre del diálogo.
      void waitForNewHistoryEvent(queryClient, tirePublicId, previousEvents)
    },
  })
}
