import type { ReactNode } from 'react'
import { PATHS } from '@/app/paths'
import { PageTabs } from '@/components/navigation/PageTabs'
import { COLLECTION_COPY } from '@/features/collection/messages'
import { PageHeader } from '@/components/layout/PageHeader'

/**
 * Intestazione della sezione Collezione (tavole Collezione e Collezione-Cielo): titolo e schede
 * "Carte" e "Il tuo Cielo"; a destra quello che serve alla scheda aperta.
 */
export function CollectionHeader({ aside }: { aside?: ReactNode }) {
  return (
    <PageHeader
      title={COLLECTION_COPY.title}
      tabs={
        <PageTabs
          label={COLLECTION_COPY.tabsLabel}
          tabs={[
            { to: PATHS.collection, label: COLLECTION_COPY.tabs.cards },
            { to: PATHS.deck, label: COLLECTION_COPY.tabs.sky },
          ]}
        />
      }
      aside={aside}
    />
  )
}
