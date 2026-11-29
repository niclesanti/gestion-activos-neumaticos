import * as React from "react"

import { ChevronDownIcon, ChevronUpIcon } from "lucide-react"
import { useTranslation } from "react-i18next"

import {
  InputGroup,
  InputGroupAddon,
  InputGroupButton,
  InputGroupInput,
} from "@/components/ui/input-group"
import { cn } from "@/lib/utils"

type NumberInputProps = Omit<React.ComponentProps<"input">, "type">

/**
 * Input numérico con flechas del tema en lugar de las nativas del navegador.
 * Acepta las mismas props que `Input` (incluido el `ref`), así que se usa con
 * `{...register(...)}` de react-hook-form igual que un input común.
 */
export function NumberInput({
  ref,
  className,
  disabled,
  ...props
}: NumberInputProps) {
  const { t } = useTranslation()
  const inputRef = React.useRef<HTMLInputElement | null>(null)

  const setRefs = React.useCallback(
    (node: HTMLInputElement | null) => {
      inputRef.current = node
      if (typeof ref === "function") return ref(node)
      if (ref) ref.current = node
    },
    [ref]
  )

  const step = (direction: 1 | -1) => {
    const input = inputRef.current
    if (!input || input.disabled || input.readOnly) return
    if (input.step === "any") {
      // stepUp/stepDown lanzan con step="any": se usa paso 1 a mano.
      const min = input.min === "" ? -Infinity : Number(input.min)
      const max = input.max === "" ? Infinity : Number(input.max)
      const current = input.value === "" ? 0 : Number(input.value)
      const next = Math.min(max, Math.max(min, current + direction))
      // Setter nativo: si se asigna input.value, React no detecta el cambio.
      setNativeValue(input, String(next))
    } else if (direction === 1) {
      input.stepUp()
    } else {
      input.stepDown()
    }
    // Avisa el cambio para que react-hook-form (que escucha el input) lo registre.
    input.dispatchEvent(new Event("input", { bubbles: true }))
  }

  return (
    <InputGroup data-disabled={disabled ? true : undefined}>
      <InputGroupInput
        ref={setRefs}
        type="number"
        disabled={disabled}
        className={cn(
          "[appearance:textfield] [&::-webkit-inner-spin-button]:appearance-none [&::-webkit-outer-spin-button]:appearance-none",
          className
        )}
        {...props}
      />
      <InputGroupAddon align="inline-end" className="gap-0">
        <InputGroupButton
          size="icon-xs"
          tabIndex={-1}
          aria-label={t("numberInput.increment")}
          disabled={disabled}
          onClick={() => step(1)}
        >
          <ChevronUpIcon />
        </InputGroupButton>
        <InputGroupButton
          size="icon-xs"
          tabIndex={-1}
          aria-label={t("numberInput.decrement")}
          disabled={disabled}
          onClick={() => step(-1)}
        >
          <ChevronDownIcon />
        </InputGroupButton>
      </InputGroupAddon>
    </InputGroup>
  )
}

function setNativeValue(input: HTMLInputElement, value: string) {
  Object.getOwnPropertyDescriptor(
    HTMLInputElement.prototype,
    "value"
  )?.set?.call(input, value)
}
