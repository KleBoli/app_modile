    package com.example.proggetto_app.activities

    import FriendRequestsFragment
    import PageAdapter
    import android.animation.LayoutTransition
    import android.app.Dialog
    import android.content.Context
    import android.content.Intent
    import android.os.Bundle
    import android.util.Log

    import android.view.Gravity
    import android.view.LayoutInflater
    import android.view.View
    import android.view.WindowManager
    import android.widget.Button
    import android.widget.EditText
    import android.widget.ImageButton
    import android.widget.ImageView
    import android.widget.LinearLayout
    import android.widget.TableRow
    import android.widget.TextView
    import android.widget.Toast

    import androidx.appcompat.app.AppCompatActivity
    import androidx.core.view.GravityCompat
    import androidx.drawerlayout.widget.DrawerLayout
    import androidx.fragment.app.Fragment
    import androidx.viewpager.widget.ViewPager
    import com.example.proggetto_app.R
    import com.example.proggetto_app.activities.login.LoginActivity
    import com.example.proggetto_app.fragments.ListaAmiciFragment
    import com.example.proggetto_app.fragments.MessageListFragment
    import com.example.proggetto_app.models.MessageOpenChatBox
    import com.example.proggetto_app.models.db.Chat
    import com.example.proggetto_app.models.db.SendFriendReq
    import com.google.android.material.bottomnavigation.BottomNavigationView
    import com.google.android.material.bottomsheet.BottomSheetDialog
    import com.google.android.material.floatingactionbutton.FloatingActionButton
    import com.google.android.material.navigation.NavigationView
    import com.google.android.material.tabs.TabLayout
    import com.google.firebase.Timestamp
    import java.time.Instant
    import java.util.Date


    class MainActivity : AppCompatActivity() {
        private lateinit var burgerMenu : ImageButton
        private lateinit var drawerLayout : DrawerLayout;
        private lateinit var labelUsernameBurger: TextView
        private lateinit var labelEmailBurger: TextView
        private var isBurgerMenuInitialized = false
        private lateinit var sessionManager: SessionManager
        private lateinit var notification: SendFriendReq
        var openChats: MutableList<MessageOpenChatBox> = mutableListOf()
        private lateinit var ch : Chat

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)

            sessionManager = SessionManager(this)
            notification = SendFriendReq()


            if (!sessionManager.isValidSession()) {
                redirectToLogin()
                return
            }
            notification.recieveNotification(sessionManager.getUsername().toString(), this)
            setContentView(R.layout.activity_main)

            val viewPager = findViewById<ViewPager>(R.id.viewPager)
            val adapter = PageAdapter(supportFragmentManager, this)
            viewPager.adapter = adapter

            ch = Chat()
            ch.getAllOpenedChat(sessionManager.getUsername()!!) { chat ->
                sessionManager.updateOpenChat(chat)
                openChats.add(chat)

                // Ora puoi accedere direttamente al fragment
                adapter.openedChatFragment.updateChatList()
            }

            val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
            tabLayout.setupWithViewPager(viewPager)

            val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

            // Find the DrawerLayout and the ImageButton
            drawerLayout = findViewById(R.id.drawer_layout)
            burgerMenu = findViewById(R.id.burgerMenu)


            sessionManager = SessionManager(this)


            // Set up the burger menu to open the drawer
            burgerMenu.setOnClickListener {
                val navigationView: NavigationView = findViewById(R.id.nav_view)
                // Open the drawer when the burger menu is clicked
                drawerLayout.openDrawer(GravityCompat.START)
                // Initialize email and username only once
                if (!isBurgerMenuInitialized) {
                    setEmailUsernameBurgerMenu(this)
                    isBurgerMenuInitialized = true
                }
                openBurgerMenu(navigationView)
            }


            /*fabButton.setOnClickListener {
                val bottomSheetView = LayoutInflater.from(this).inflate(R.layout.bottomsheetlayout, null)
                val bottomSheetDialog = BottomSheetDialog(this)
                bottomSheetDialog.setContentView(bottomSheetView)
                val sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                val userType = sharedPreferences.getString("userType", "default")
                // Apply custom animation to the bottom sheet
                bottomSheetDialog.window?.setWindowAnimations(R.style.BottomSheetAnimation)
                if (userType == "Utente"){
                    val layoutModificaTask: LinearLayout = bottomSheetView.findViewById(R.id.layoutModificaTask)
                    val layoutCreaTask: LinearLayout = bottomSheetView.findViewById(R.id.layoutCreaTask)
                    layoutModificaTask.visibility = View.GONE
                    layoutCreaTask.visibility = View.GONE
                }
                // Handle cancel button click
                val cancelButton = bottomSheetView.findViewById<ImageView>(R.id.cancelButton)
                cancelButton.setOnClickListener {
                    bottomSheetDialog.dismiss()
                }

                val addUser: TextView = bottomSheetView.findViewById<TextView>(R.id.addUser)
                addUser.setOnClickListener {
                    searchFriendtoAdd()
                }

                val messageUser : TextView = bottomSheetView.findViewById<TextView>(R.id.messaggia)
                messageUser.setOnClickListener{
                    bottomSheetDialog.dismiss()
                    selectUserToMsg()
                }

                val createTask: TextView = bottomSheetView.findViewById<TextView>(R.id.creaTask)
                createTask.setOnClickListener {
                    createTask()
                }
                bottomSheetDialog.show()
            }*/

            bottomNav.setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.nav_msg -> {
                        //Toast.makeText(this, "Home", Toast.LENGTH_SHORT).show()
                        selectUserToMsg()
                        true
                    }
                    R.id.nav_addFirend -> {
                        searchFriendtoAdd()
                        true
                    }
                    R.id.nav_makeTask -> {
                        //Toast.makeText(this, "Profilo", Toast.LENGTH_SHORT).show()
                        createTask()
                        true
                    }
                    else -> false
                }
            }
        }


        fun openBurgerMenu(navigationView: NavigationView) {
            navigationView.setNavigationItemSelectedListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.menu_lista_amici -> {
                        Log.d("MenuDebug", "Lista amici Clicked")
                        Toast.makeText(this, "Lista amici Clicked", Toast.LENGTH_SHORT).show()
                        val listaAmiciFragment = ListaAmiciFragment()
                        openFragment(listaAmiciFragment, hideActivityLayout = true)
                    }
                    R.id.menu_home -> {
                        Log.d("MenuDebug", "Home Clicked")
                        Toast.makeText(this, "Home Clicked", Toast.LENGTH_SHORT).show()

                    }
                    R.id.menu_settings -> {
                        Log.d("MenuDebug", "Settings Clicked")
                        Toast.makeText(this, "Settings Clicked", Toast.LENGTH_SHORT).show()
                    }
                    R.id.menu_logout -> {
                        Toast.makeText(this, "Logout Clicked", Toast.LENGTH_SHORT).show()
                        logout()
                    }
                    R.id.menu_requests -> {
                        Log.d("MenuDebug", "Friend Request Clicked")
                        Toast.makeText(this, "Friend Request Clicked", Toast.LENGTH_SHORT).show()
                        val friendRequestFragment = FriendRequestsFragment()
                        openFragment(friendRequestFragment, hideActivityLayout = true)
                    }
                }
                drawerLayout.closeDrawer(GravityCompat.START)
                true // Restituisce true per segnare l'azione come gestita
            }
        }

        fun setEmailUsernameBurgerMenu(context : Context){
            labelUsernameBurger = findViewById<TextView>(R.id.usernameBurgerMenu)
            labelEmailBurger = findViewById<TextView>(R.id.emailBurgerMenu)
            if (true) {
                // Update the email TextView
                labelEmailBurger.text = sessionManager.getUserEmail()
                labelUsernameBurger.text = sessionManager.getUsername()
            } else {
                labelEmailBurger.text = "No email found"
                labelUsernameBurger.text = "Guest"
            }
        }




        override fun onBackPressed() {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                // Check if the current fragment is FriendRequestsFragment
                val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
                if (currentFragment is FriendRequestsFragment) {
                    // Restore visibility of the views when navigating back
                    setVisibility(false)  // Restore views
                }
                super.onBackPressed() // Proceed with normal back press
            }
        }


        fun openFragment(fragment: Fragment, hideActivityLayout: Boolean = false) {
            // Hide the Activity layout if needed
            if (hideActivityLayout) {
                setVisibility(true)
            } else {
                setVisibility(false)
            }

            // Add the fragment transaction
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)  // Add to back stack to handle back navigation
                .commit()
        }

        public fun setVisibility(hideActivityLayout: Boolean){
            if (hideActivityLayout){
                // Hide DrawerLayout, TabLayout, ViewPager, and FloatingActionButton
                //drawerLayout.visibility = View.GONE
                findViewById<TableRow>(R.id.tableRow).visibility = View.GONE
                findViewById<TabLayout>(R.id.tabLayout).visibility = View.GONE
                findViewById<ViewPager>(R.id.viewPager).visibility = View.GONE
                findViewById<BottomNavigationView>(R.id.bottom_navigation).visibility = View.GONE
            }else{
                // Restore visibility of the views
                drawerLayout.visibility = View.VISIBLE
                findViewById<TableRow>(R.id.tableRow).visibility = View.VISIBLE
                findViewById<TabLayout>(R.id.tabLayout).visibility = View.VISIBLE
                findViewById<ViewPager>(R.id.viewPager).visibility = View.VISIBLE
                findViewById<BottomNavigationView>(R.id.bottom_navigation).visibility = View.VISIBLE
            }
        }

        fun selectUserToMsg(){
            val messageListFragment = MessageListFragment()
            sessionManager.setloadChat(false)
            openFragment(messageListFragment, hideActivityLayout = true)
        }

        override fun onResume() {
            super.onResume()
            if (sessionManager.shouldLoadChat()) {
                selectUserToMsg()
                sessionManager.setShouldLoadChat(false)  // Resetta il flag
            }
        }


        fun searchFriendtoAdd(){
            // Inflate the new user view
            val addNewUserView = LayoutInflater.from(this).inflate(R.layout.add_user, null)

            // Create a Dialog for the new user view
            val addUserDialog = Dialog(this)
            addUserDialog.setContentView(addNewUserView)

            // Set the dialog to appear in the center of the screen
            addUserDialog.window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            addUserDialog.window?.setGravity(Gravity.CENTER)

            // Apply the custom animation to the dialog
            addUserDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation

            val addUserButton : Button = addNewUserView.findViewById<Button>(R.id.addUserButton)
            addUserButton.setOnClickListener{
                val usernameFieldAdd : EditText = addNewUserView.findViewById<EditText>(R.id.addUserEditText)
                var istanza : SendFriendReq = SendFriendReq()
                istanza.addUser(this, usernameFieldAdd)
                sessionManager.setUsernameReceiver(usernameFieldAdd.text.toString())
                istanza.sendNotification(sessionManager.getUsername().toString(), sessionManager.getUserNameReceiver().toString())

            }
            // Show the dialog
            addUserDialog.show()
        }

        fun createTask(){
            // Inflate the new user view
            val createNewTaskView = LayoutInflater.from(this).inflate(R.layout.make_task, null)

            // Create a Dialog for the new user view
            val createNewTaskDialog = Dialog(this)
            createNewTaskDialog.setContentView(createNewTaskView)

            // Set the dialog to appear in the center of the screen
            createNewTaskDialog.window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            createNewTaskDialog.window?.setGravity(Gravity.CENTER)

            // Apply the custom animation to the dialog
            createNewTaskDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation


            /*val addUserButton : Button = addNewUserView.findViewById<Button>(R.id.addUserButton)
            addUserButton.setOnClickListener{
                val usernameFieldAdd : EditText = addNewUserView.findViewById<EditText>(R.id.addUserEditText)
                var istanza : SendFriendReq = SendFriendReq()
                istanza.addUser(this, usernameFieldAdd)
            }*/


            val closeButton = createNewTaskView.findViewById<Button>(R.id.button_indietro_maketask)
            closeButton.setOnClickListener {
                createNewTaskDialog.dismiss() // Close the dialog
            }

            // Show the dialog
            createNewTaskDialog.show()
        }

        fun createChatRoom(user1: String, user2: String) {
            val ch = Chat()
            ch.createChatRoomDb(user1, user2, this) { chatRoomId ->
                if (chatRoomId != null) {
                    Log.d("TAG", "Chatroom ID: $chatRoomId")
                    sessionManager.setChatRoomId(chatRoomId)
                    startActivity(Intent(this, ChatRoomActivity::class.java))
                    // Finish the MainActivity
                    finish() // This finishes the MainActivity
                } else {
                    // Handle the error case if chatRoomId is null
                    Log.w("TAG", "Failed to retrieve or create chatroom")
                }
            }
        }

        // Handle the logout logic
        fun logout() {
            sessionManager.clearSession()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        private fun redirectToLogin() {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }


    }