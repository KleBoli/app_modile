import android.content.Context
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import com.example.proggetto_app.R


class PageAdapter(fm: FragmentManager, val context: Context) : FragmentPagerAdapter(fm) {
    val openedChatFragment = OpenedChatFragment()
    val taskViewFragment = TaskViewFragment()
    val scoreFragment = ScoreFragment()

    override fun getCount(): Int = 3

    override fun getItem(position: Int): Fragment {
        return when (position) {
            0 -> openedChatFragment
            1 -> taskViewFragment
            2 -> scoreFragment
            else -> openedChatFragment
        }
    }

    override fun getPageTitle(position: Int): CharSequence? {
        return when (position) {
            0 -> "Chat"
            1 -> "Tasks"
            2 -> "Score"
            else -> null
        }
    }
}




