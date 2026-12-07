import {
  useMutation,
  useQueryClient,
  type InfiniteData,
  type QueryClient,
} from "@tanstack/react-query"

import { storeTire, type TireEvent } from "@/features/tires/api/tires-api"
import { tireHistoryKey } from "@/features/tires/hooks/use-tire-history"
import type { Page } from "@/lib/api/page"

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
      previousEvents: countEvents(queryClient, tirePublicId),
    }),
    onSuccess: async (tire, _centerPublicId, { previousEvents }) => {
      queryClient.setQueryData(["tires", "detail", tirePublicId], tire)
      await queryClient.invalidateQueries({ queryKey: ["tires"] })
      // Sin `await`: no demora el aviso de éxito ni el cierre del diálogo.
      void waitForNewEvent(queryClient, tirePublicId, previousEvents)
    },
  })
}

/** Total de eventos del historial en caché; undefined si nunca se cargó. */
function countEvents(queryClient: QueryClient, publicId: string) {
  return queryClient.getQueryData<InfiniteData<Page<TireEvent>>>(
    tireHistoryKey(publicId)
  )?.pages[0]?.page.totalElements
}

/**
 * El backend graba el evento de stock después de responder (listener
 * asíncrono), así que el primer refetch del historial puede llegar antes. Se
 * vuelve a pedir unas pocas veces hasta que aparezca.
 */
async function waitForNewEvent(
  queryClient: QueryClient,
  publicId: string,
  previousEvents: number | undefined
) {
  if (previousEvents === undefined) return
  for (const delayMs of [500, 1500, 3000]) {
    if ((countEvents(queryClient, publicId) ?? 0) > previousEvents) return
    await new Promise((resolve) => setTimeout(resolve, delayMs))
    await queryClient.invalidateQueries({ queryKey: tireHistoryKey(publicId) })
  }
}
