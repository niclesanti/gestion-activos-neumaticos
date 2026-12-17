import { useMutation, useQueryClient } from "@tanstack/react-query"

import { sendTireToRepair } from "@/features/tires/api/tires-api"
import {
  countHistoryEvents,
  waitForNewHistoryEvent,
} from "@/features/tires/hooks/use-tire-history"
import type { SendToRepairValues } from "@/features/tires/schemas/send-to-repair-schema"

/**
 * Envía un neumático a un servicio de reparación. Al terminar guarda la ficha
 * devuelta y refresca `["tires"]`: el listado, el stock del centro de origen y
 * la carga de cada servicio cambiaron.
 */
export function useSendToRepair(tirePublicId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (values: SendToRepairValues) =>
      sendTireToRepair(tirePublicId, values),
    onMutate: () => ({
      previousEvents: countHistoryEvents(queryClient, tirePublicId),
    }),
    onSuccess: async (tire, _values, { previousEvents }) => {
      queryClient.setQueryData(["tires", "detail", tirePublicId], tire)
      await queryClient.invalidateQueries({ queryKey: ["tires"] })
      // Sin `await`: no demora el aviso de éxito ni el cierre del diálogo.
      void waitForNewHistoryEvent(queryClient, tirePublicId, previousEvents)
    },
  })
}
