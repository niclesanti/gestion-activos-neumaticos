import * as React from "react"

import { Outlet } from "react-router-dom"

import { AppHeader } from "@/components/layout/app-header"
import { AppSidebar } from "@/components/layout/app-sidebar"
import { MobileBottomNav } from "@/components/layout/mobile-bottom-nav"
import { ScrollArea } from "@/components/ui/scroll-area"
import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar"
import { useCurrentUser } from "@/features/auth/hooks/use-current-user"
import { AccessLevelContext } from "@/lib/access"
import { SessionUserContext } from "@/lib/current-user"

/** Nombre de la cookie que escribe SidebarProvider al abrir/cerrar la sidebar. */
const SIDEBAR_COOKIE_NAME = "sidebar_state"

/**
 * SidebarProvider persiste el estado en una cookie pero no la lee (en el
 * ejemplo de shadcn eso lo hace el servidor). Al ser una SPA la leemos acá.
 */
function readSidebarState() {
  const match = document.cookie.match(
    new RegExp(`(?:^|; )${SIDEBAR_COOKIE_NAME}=([^;]*)`)
  )
  return match ? match[1] !== "false" : true
}

/**
 * Shell de la aplicación: sidebar y header fijos, y scroll confinado al
 * contenido de la página (h-svh + overflow-hidden en el marco, ScrollArea sólo
 * alrededor del Outlet). El Root es un ítem flex (min-h-0 flex-1) de un padre
 * con alto definido, así que su Viewport (size-full) toma ese alto y scrollea
 * adentro. El padding va en un div interno: pb-24 despeja la MobileBottomNav.
 */
export function AppLayout() {
  const user = useCurrentUser()
  const sessionUser = React.useMemo(
    () => (user ? { name: user.name, accessLevel: user.accessLevel } : null),
    [user?.name, user?.accessLevel] // eslint-disable-line react-hooks/exhaustive-deps
  )

  return (
    // Las páginas leen el nivel con `useAccessLevel` (no pueden importar auth).
    <AccessLevelContext value={user?.accessLevel ?? null}>
      <SessionUserContext value={sessionUser}>
        <SidebarProvider
          defaultOpen={readSidebarState()}
          className="h-svh overflow-hidden"
        >
          <AppSidebar />
          <SidebarInset className="h-svh overflow-hidden">
            <AppHeader />
            <ScrollArea className="min-h-0 flex-1">
              <div className="p-4 pb-24 md:pb-4">
                <Outlet />
              </div>
            </ScrollArea>
            <MobileBottomNav />
          </SidebarInset>
        </SidebarProvider>
      </SessionUserContext>
    </AccessLevelContext>
  )
}
