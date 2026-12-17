import { z } from "zod"

/** Mismos valores que `TipoReparacion` en el backend. */
export const REPAIR_TYPES = [
  "HOMBROS",
  "RECAPADO",
  "VULCANIZADO",
  "OTROS",
] as const
export type RepairType = (typeof REPAIR_TYPES)[number]

/** Mismo límite que `EnvioReparacionRequestDTO.comentario`. */
const MAX_COMMENT_LENGTH = 512

/** Los mensajes son claves del namespace `tires`. */
export const sendToRepairSchema = z.object({
  servicioPublicId: z.string().min(1, "validation.required"),
  tipoReparacion: z.enum(REPAIR_TYPES, { error: "validation.required" }),
  comentario: z.string().max(MAX_COMMENT_LENGTH, "validation.commentTooLong"),
})

export type SendToRepairInput = z.input<typeof sendToRepairSchema>
export type SendToRepairValues = z.output<typeof sendToRepairSchema>
