import { RulesGuide } from '@/features/guide/rules/RulesGuide'
import { PublicPage } from '@/features/landing/components/PublicPage'

/**
 * Regolamento pubblico (`/regolamento`, dal piede della landing): la stessa Guida per chi non è
 * ancora entrato, nel guscio delle pagine pubbliche.
 */
export function PublicGuidePage() {
  return (
    <PublicPage current="rules" footer={false}>
      <RulesGuide variant="public" />
    </PublicPage>
  )
}
