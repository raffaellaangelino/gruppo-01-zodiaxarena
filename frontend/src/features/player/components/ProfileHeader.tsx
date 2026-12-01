import { PATHS } from '@/app/paths'
import { PageTabs } from '@/components/navigation/PageTabs'
import { SecondaryLink } from '@/components/ui/SecondaryButton'
import { PageHeader } from '@/components/layout/PageHeader'

/**
 * Testata comune di Profilo e Amici (tavole Profilo e Gruppi): il titolo, le schede "Il tuo
 * profilo" e "Amici" e, a destra, "Impostazioni".
 */
export function ProfileHeader() {
  return (
    <PageHeader
      title="Profilo"
      tabs={
        <PageTabs
          label="Sezioni del profilo"
          tabs={[
            { to: PATHS.profile, label: 'Il tuo profilo' },
            { to: PATHS.friends, label: 'Amici' },
          ]}
        />
      }
      aside={
        <SecondaryLink to={PATHS.settings} className="w-52 max-sm:w-full">
          Impostazioni
        </SecondaryLink>
      }
    />
  )
}
