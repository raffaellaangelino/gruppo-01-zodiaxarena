import { PAGE_DESCRIPTIONS } from '@/app/pageDescriptions'
import { PageMeta } from '@/app/seo'
import { RulesGuide } from '@/features/guide/rules/RulesGuide'
import { PublicPage } from '@/features/landing/components/PublicPage'

/**
 * Regolamento pubblico (`/regolamento`, dal piede della landing): la stessa Guida per chi non è
 * ancora entrato, nel guscio delle pagine pubbliche.
 */
export function PublicGuidePage() {
  return (
    <PublicPage current="rules" footer={false}>
      <PageMeta description={PAGE_DESCRIPTIONS.rules} />
      <RulesGuide variant="public" />
    </PublicPage>
  )
}
