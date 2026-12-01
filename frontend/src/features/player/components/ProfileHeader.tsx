import { PATHS } from '@/app/paths'
import { PageTabs } from '@/components/navigation/PageTabs'
import { SecondaryLink } from '@/components/ui/SecondaryButton'

/**
 * Testata comune di Profilo e Amici (tavole Profilo e Gruppi): il titolo, le schede "Il tuo
 * profilo" e "Amici" e, a destra, "Impostazioni".
 */
export function ProfileHeader() {
  return (
    <header className="flex flex-wrap items-end justify-between gap-x-10 gap-y-4 pt-6 xl:pt-8">
      <div className="flex flex-wrap items-end gap-x-10 gap-y-2">
        <h1 className="text-text type-h1-m xl:type-h1">Profilo</h1>
        <PageTabs
          label="Sezioni del profilo"
          tabs={[
            { to: PATHS.profile, label: 'Il tuo profilo' },
            { to: PATHS.friends, label: 'Amici' },
          ]}
        />
      </div>
      <SecondaryLink to={PATHS.settings} className="w-52 max-sm:w-full">
        Impostazioni
      </SecondaryLink>
    </header>
  )
}
