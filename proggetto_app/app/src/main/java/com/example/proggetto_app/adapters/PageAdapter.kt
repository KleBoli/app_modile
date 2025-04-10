import android.content.Context
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import com.example.proggetto_app.R


class PageAdapter(fm:FragmentManager, val context: Context) : FragmentPagerAdapter(fm) {
    override fun getCount(): Int {
        return 3;
    }

    override fun getItem(position: Int): Fragment {
        when(position) {
            0 -> {
                return OpenedChatFragment()
            }
            1 -> {
                return TaskViewFragment()
            }
            2 -> {
                return ScoreFragment()
            }
            else -> {
                return OpenedChatFragment()
            }
        }
    }

    override fun getPageTitle(position: Int): CharSequence? {
        return when (position) {
            0 -> context.getString(R.string.tab_chat)
            1 -> context.getString(R.string.tab_view_task)
            2 -> context.getString(R.string.tab_profile)
            else -> null
        }
    }

}



