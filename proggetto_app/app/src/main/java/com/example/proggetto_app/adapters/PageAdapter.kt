import android.content.Context
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import androidx.fragment.app.FragmentStatePagerAdapter
import com.example.proggetto_app.activities.SessionManager

/**
 * Adapter per ViewPager che gestisce la navigazione tra tre Fragment principali dell'app:
 *  - AssignedTaskFragment: per visualizzare i task assegnati
 *  - OpenedChatFragment: per visualizzare le chat aperte
 *  - UserStatFragment: per visualizzare le statistiche utente
 *
 * Usa FragmentStatePagerAdapter con comportamento BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT,
 * garantendo il corretto ciclo di vita dei fragment caricati nel ViewPager.
 *
 * @param fm FragmentManager necessario per gestire i fragment nel ViewPager
 * @param context Contesto dell'applicazione o activity che ospita il ViewPager
 */


class PageAdapter(fm: FragmentManager, val context: Context) : FragmentStatePagerAdapter(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
    private lateinit var sessionManager: SessionManager
    val openedChatFragment = OpenedChatFragment()
    val taskViewFragment = AssignedTaskFragment()
    val scoreFragment = UserStatFragment()

    override fun getCount(): Int = 3

    override fun getItem(position: Int): Fragment {
        return when (position) {
            0 -> taskViewFragment
            1 -> openedChatFragment
            2 -> scoreFragment
            else -> openedChatFragment
        }
    }

    override fun getPageTitle(position: Int): CharSequence? {
        return when (position) {
            0 -> "Tasks"
            1 -> "Chat"
            2 -> "Score"
            else -> null
        }
    }
}




