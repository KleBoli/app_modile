import android.content.Context
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter


class PageAdapter(fm: FragmentManager, val context: Context) : FragmentPagerAdapter(fm) {
    val openedChatFragment = OpenedChatFragment()
    val taskViewFragment = AssignedTaskFragment()
    val scoreFragment = ScoreFragment()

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




