    package com.example.proggetto_app.activities
    import FriendRequestsFragment
    import PageAdapter
    import android.animation.LayoutTransition
    import android.annotation.SuppressLint
    import android.app.Dialog
    import android.content.Context
    import android.content.Intent
    import android.graphics.Color
    import android.os.Bundle
    import android.util.Log
    import android.view.Gravity
    import android.view.LayoutInflater
    import android.view.View
    import android.view.ViewGroup
    import android.view.WindowManager
    import android.widget.BaseExpandableListAdapter
    import android.widget.Button
    import android.widget.CalendarView
    import android.widget.EditText
    import android.widget.ExpandableListView
    import android.widget.FrameLayout
    import android.widget.ImageButton
    import android.widget.ImageView
    import android.widget.LinearLayout
    import android.widget.TableRow
    import android.widget.TextView
    import android.widget.TimePicker
    import android.widget.Toast
    import androidx.appcompat.app.AppCompatActivity
    import androidx.core.view.GravityCompat
    import androidx.drawerlayout.widget.DrawerLayout
    import androidx.fragment.app.Fragment
    import androidx.viewpager.widget.ViewPager
    import androidx.viewpager2.widget.ViewPager2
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
    import com.bumptech.glide.Glide
    import com.example.proggetto_app.models.AssignedTask
    import com.example.proggetto_app.models.MakeTask
    import com.example.proggetto_app.models.db.Messages
    import com.example.proggetto_app.models.db.Tasks
    import com.google.firebase.auth.FirebaseAuth
    import com.google.firebase.database.FirebaseDatabase
    import com.google.firebase.firestore.FirebaseFirestore
    import com.google.firebase.messaging.FirebaseMessaging
    import java.text.SimpleDateFormat
    import java.util.Calendar
    import java.util.Locale

    class MainActivity : AppCompatActivity() {
        private lateinit var burgerMenu : ImageButton
        private lateinit var buttonNotfication : ImageButton
        private lateinit var drawerLayout : DrawerLayout;
        private lateinit var labelUsernameBurger: TextView
        private lateinit var labelEmailBurger: TextView
        private lateinit var profilePic : ImageView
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
           // notification.recieveNotification(sessionManager.getUsername().toString(), this)
            setContentView(R.layout.activity_main)


            val viewPager = findViewById<ViewPager>(R.id.viewPager)
            val adapter = PageAdapter(supportFragmentManager, this)
            viewPager.adapter = adapter

            // Load saved page index from SessionManager
            sessionManager = SessionManager(this)
            val savedPage = sessionManager.getPageIndex()
            viewPager.currentItem = savedPage

            // Save page index on change
            viewPager.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
                override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}

                override fun onPageSelected(position: Int) {
                    sessionManager.setPageIndex(position)
                }

                override fun onPageScrollStateChanged(state: Int) {}
            })



            ch = Chat()
            ch.getAllOpenedChat(this, sessionManager.getUsername()!!) { chat ->
                sessionManager.updateOpenChat(chat)
                openChats.add(chat)

                // Ora puoi accedere direttamente al fragment
                adapter.openedChatFragment.updateChatList()
            }

            val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
            tabLayout.setupWithViewPager(viewPager)

            // Find the DrawerLayout and the ImageButton
            drawerLayout = findViewById(R.id.drawer_layout)
            burgerMenu = findViewById(R.id.burgerMenu)
            buttonNotfication = findViewById(R.id.notificationOn)

            // Inizializzazione icona all'avvio
            val currentState = sessionManager.isNotificationEnabled()
            val initialIcon = if (currentState) {
                R.drawable.notification_bell_on_svgrepo_com
            } else {
                R.drawable.notification_bell_off_svgrepo_com
            }
            buttonNotfication.setImageResource(initialIcon)

            buttonNotfication.setOnClickListener {
                val enabled = sessionManager.isNotificationEnabled()
                val newState = !enabled

                sessionManager.setNotificationEnabled(newState)

                // Cambia icona con animazione fade-in
                val newIcon = if (newState) {
                    R.drawable.notification_bell_on_svgrepo_com
                } else {
                    R.drawable.notification_bell_off_svgrepo_com
                }

                // Fai una semplice animazione di fade-out + setImageResource + fade-in
                buttonNotfication.animate().alpha(0f).setDuration(150).withEndAction {
                    buttonNotfication.setImageResource(newIcon)
                    buttonNotfication.animate().alpha(1f).setDuration(150).start()
                }.start()
            }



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

            val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
            val userType = sessionManager.getUserType()

            bottomNav.menu.clear() // Rimuove il menu attuale

            if (userType == "Caregiver") {
                bottomNav.inflateMenu(R.menu.bottom_nav_caregiver)
            } else {
                bottomNav.inflateMenu(R.menu.bottom_nav_utente)
            }

            bottomNav.setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.nav_msg -> {
                        selectUserToMsg()
                        true
                    }

                    R.id.nav_addFirend -> {
                        searchFriendtoAdd()
                        true
                    }

                    R.id.nav_makeTask -> {
                       // createTask()
                        startActivity(Intent(this, MakeTaskActivity::class.java))
                        finish()
                        true
                    }

                    R.id.nav_premi -> {
                        Toast.makeText(this, "Premi selezionato", Toast.LENGTH_SHORT).show()
                        true
                    }

                    else -> false
                }
            }


            getFCMToken()
        }


        fun openBurgerMenu(navigationView: NavigationView) {
            navigationView.setNavigationItemSelectedListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.menu_mia_posizione -> {
                        Log.d("MenuDebug", "Mia posizione")
                        Toast.makeText(this, "Mia posizione Clicked", Toast.LENGTH_SHORT).show()
                        mostraPosizione()
                    }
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


        fun setEmailUsernameBurgerMenu(context: Context) {
            profilePic = findViewById(R.id.imageProfilePic)
            labelUsernameBurger = findViewById(R.id.usernameBurgerMenu)
            labelEmailBurger = findViewById(R.id.emailBurgerMenu)
            val sessionManager = SessionManager(context)
            labelEmailBurger.text = sessionManager.getUserEmail() ?: "No email found"
            labelUsernameBurger.text = sessionManager.getUsername() ?: "Guest"

            // Carica immagine del profilo se presente
            val profilePicUrl = sessionManager.getProfilePicUrl()
            if (!profilePicUrl.isNullOrEmpty()) {
                Glide.with(this)
                    .load(profilePicUrl)
                    .circleCrop()
                    .into(profilePic)
            }else{
                //profilePic.setImageResource(R.drawable.logo_login)
            }

            profilePic.setOnClickListener{
                startActivity(Intent(this, ProfileActivity::class.java))
                finish()
            }
        }





        // Add this to your MainActivity class - Updated methods only

        fun openFragment(fragment: Fragment, hideActivityLayout: Boolean = false) {
            // Show/hide the fragment container
            val fragmentContainer = findViewById<FrameLayout>(R.id.fragment_container)
            val viewPager = findViewById<ViewPager>(R.id.viewPager)

            if (hideActivityLayout) {
                // Hide main content and show fragment container
                setVisibility(true)
                fragmentContainer.visibility = View.VISIBLE
                viewPager.visibility = View.GONE
            } else {
                // Show main content and hide fragment container
                setVisibility(false)
                fragmentContainer.visibility = View.GONE
                viewPager.visibility = View.VISIBLE
            }

            // Add the fragment transaction
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)  // Add to back stack to handle back navigation
                .commit()
        }

        public fun setVisibility(hideActivityLayout: Boolean){
            if (hideActivityLayout){
                // Hide UI elements but keep ViewPager handling separate
                findViewById<TableRow>(R.id.tableRow).visibility = View.GONE
                findViewById<TabLayout>(R.id.tabLayout).visibility = View.GONE
                findViewById<BottomNavigationView>(R.id.bottom_navigation).visibility = View.GONE
                // ViewPager visibility handled in openFragment
            }else{
                // Restore visibility of the views
                findViewById<TableRow>(R.id.tableRow).visibility = View.VISIBLE
                findViewById<TabLayout>(R.id.tabLayout).visibility = View.VISIBLE
                findViewById<BottomNavigationView>(R.id.bottom_navigation).visibility = View.VISIBLE
                // ViewPager visibility handled in openFragment
            }
        }

        override fun onBackPressed() {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                // Check if the current fragment is in fragment_container
                val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
                if (currentFragment != null) {
                    // We have a fragment open, close it and restore main content
                    supportFragmentManager.popBackStack()

                    // Restore main content visibility
                    findViewById<FrameLayout>(R.id.fragment_container).visibility = View.GONE
                    findViewById<ViewPager>(R.id.viewPager).visibility = View.VISIBLE
                    setVisibility(false)  // Restore other views
                } else {
                    super.onBackPressed() // Proceed with normal back press
                }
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
                //selectUserToMsg()
                sessionManager.setloadChat(false)
                sessionManager.setShouldLoadChat(true)  // Resetta il flag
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
                //istanza.sendNotification(sessionManager.getUsername().toString(), sessionManager.getUserNameReceiver().toString())
            }
            // Show the dialog
            addUserDialog.show()
        }

        fun getFCMToken() {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    Log.d("FCM Token", token)

                    // Salva il token nel database (se vuoi)
                    val db = FirebaseFirestore.getInstance()
                    val userId = sessionManager.getUsername()
                    if (userId != null) {
                        db.collection("users").document(userId)
                            .update("fcmToken", token)
                            .addOnSuccessListener {
                                Log.d("FCM Token", "Token aggiornato in Firestore")
                            }
                            .addOnFailureListener { e ->
                                Log.e("FCM Token", "Errore nell'aggiornare il token", e)
                            }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("FCM Token", "Errore nel recuperare il token", e)
                }
        }

        fun mostraPosizione(){
            startActivity(Intent(this, MapsActivity::class.java))
            finish()
        }


        @SuppressLint("DefaultLocale", "StringFormatInvalid", "SetTextI18n")
        fun createTask(existingTask: AssignedTask? = null) {
            val createNewTaskView = LayoutInflater.from(this).inflate(R.layout.make_task, null)
            val createNewTaskDialog = Dialog(this)
            createNewTaskDialog.setContentView(createNewTaskView)
            createNewTaskDialog.setCancelable(true)
            var selectedUser: String? = null
            val displayMetrics = resources.displayMetrics
            val screenHeight = displayMetrics.heightPixels
            val selectedUserTextView = createNewTaskView.findViewById<TextView>(R.id.selectedUserTextView)

            createNewTaskDialog.window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                (screenHeight * 0.85).toInt()
            )
            createNewTaskDialog.window?.setGravity(Gravity.CENTER)
            createNewTaskDialog.window?.attributes?.windowAnimations = R.style.PopUpAnimation
            val msgList = Messages()
            val listView = createNewTaskView.findViewById<ExpandableListView>(R.id.expandableListViewTask)
            msgList.userToMessageList(this, sessionManager.getUsername().toString()) { amiciList ->
                val groupList = listOf("Utenti")
                val childNames = amiciList.map { it.userToMessage } // Estraggo solo gli username
                val childMap = hashMapOf("Utenti" to childNames)

                val adapter = object : BaseExpandableListAdapter() {
                    override fun getGroupCount(): Int = groupList.size
                    override fun getChildrenCount(groupPosition: Int): Int =
                        childMap[groupList[groupPosition]]?.size ?: 0

                    override fun getGroup(groupPosition: Int): Any = groupList[groupPosition]
                    override fun getChild(groupPosition: Int, childPosition: Int): Any =
                        childMap[groupList[groupPosition]]?.get(childPosition) ?: ""

                    override fun getGroupId(groupPosition: Int): Long = groupPosition.toLong()
                    override fun getChildId(groupPosition: Int, childPosition: Int): Long = childPosition.toLong()
                    override fun hasStableIds(): Boolean = false
                    override fun isChildSelectable(groupPosition: Int, childPosition: Int): Boolean = true

                    override fun getGroupView(
                        groupPosition: Int, isExpanded: Boolean, convertView: View?, parent: ViewGroup?
                    ): View {
                        val textView = TextView(this@MainActivity)
                        textView.text = getGroup(groupPosition).toString()
                        textView.setPadding(80, 40, 0, 40)
                        textView.textSize = 18f
                        return textView
                    }

                    override fun getChildView(
                        groupPosition: Int, childPosition: Int, isLastChild: Boolean, convertView: View?, parent: ViewGroup?
                    ): View {
                        val view = LayoutInflater.from(this@MainActivity).inflate(R.layout.item_list_child, parent, false)
                        val textView = view.findViewById<TextView>(R.id.childTextView)
                        textView.text = getChild(groupPosition, childPosition).toString()
                        return view
                    }
                }

                listView.setAdapter(adapter)
                listView.expandGroup(0)
                listView.setOnChildClickListener { _, _, groupPosition, childPosition, _ ->
                    selectedUser = childMap[groupList[groupPosition]]?.get(childPosition)
                    selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
                    Toast.makeText(this, "Hai selezionato: $selectedUser", Toast.LENGTH_SHORT).show()
                    true
                }
            }


            val assignTaskBtn = createNewTaskView.findViewById<Button>(R.id.makeTaskButton)
            val taskEditText = createNewTaskView.findViewById<EditText>(R.id.makeTaskEditText)
            val calendarView = createNewTaskView.findViewById<CalendarView>(R.id.calendarView)
            val timePicker = createNewTaskView.findViewById<TimePicker>(R.id.timePicker)
            val descrizioneEditText = createNewTaskView.findViewById<EditText>(R.id.makeTaskdescriczione)
            timePicker.setIs24HourView(true) // Imposta la modalità 24 ore

            taskEditText.setText(existingTask?.title ?: "")
            descrizioneEditText.setText(existingTask?.description ?: "")


            if (existingTask != null) {
                selectedUser = existingTask.utente
                selectedUserTextView.text = getString(R.string.utente_selezionato, selectedUser)
                val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                val date = sdf.parse(existingTask.dueDate)
                if (date != null) {
                    calendarView.date = date.time
                    val cal = Calendar.getInstance().apply { time = date }
                    timePicker.hour = cal.get(Calendar.HOUR_OF_DAY)
                    timePicker.minute = cal.get(Calendar.MINUTE)
                }
            }


            assignTaskBtn.setOnClickListener {
                // Task name
                val taskName = taskEditText.text.toString()
                val descrizione = descrizioneEditText.text.toString()

                // Data dal CalendarView
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = calendarView.date
                val day = calendar.get(Calendar.DAY_OF_MONTH)
                val month = calendar.get(Calendar.MONTH) + 1 // Mese è 0-based
                val year = calendar.get(Calendar.YEAR)

                // Ora e minuti dal TimePicker
                val hour = timePicker.hour
                val minute = timePicker.minute

                // Visualizza i dati (o usali come vuoi)
                val fullDateTime = String.format("%02d/%02d/%04d %02d:%02d", day, month, year, hour, minute)
                Toast.makeText(this, "Task: $taskName\nScadenza: $fullDateTime", Toast.LENGTH_LONG).show()
                val ts = Tasks()
                if (selectedUser != null && existingTask == null) {
                    ts.writeTaskOnDb(
                        MakeTask(
                            taskName,
                            descrizione,
                            fullDateTime,
                            getString(R.string.not_started),
                            sessionManager.getUsername().toString(),
                            selectedUser!!
                        )
                    )
                } else if(existingTask != null){
                    //tood modifica task nel db
                    ts.modifyTask(AssignedTask(
                        existingTask.id,
                        taskName,
                        descrizione,
                        fullDateTime,
                        getString(R.string.not_started),
                        selectedUser!!
                    ), sessionManager.getUsername().toString())
                    Toast.makeText(this, "Task modificato con successo.", Toast.LENGTH_LONG).show()
                }
                else {
                    Toast.makeText(this, "Seleziona un utente prima di assegnare il task", Toast.LENGTH_SHORT).show()
                }
                createNewTaskDialog.dismiss()
            }

            val closeButton = createNewTaskView.findViewById<Button>(R.id.button_indietro_maketask)
            closeButton.setOnClickListener {
                createNewTaskDialog.dismiss()
            }

            createNewTaskDialog.show()
        }

        fun createChatRoom(user1: String, user2: String) {
            val ch = Chat()
            ch.createChatRoomDb(user1, user2, this) { chatRoomId ->
                if (chatRoomId != null) {
                    Log.d("TAG", "Chatroom ID: $chatRoomId")
                    sessionManager.setChatRoomId(chatRoomId)
                    ch.getUserPfpUri(sessionManager.getNameUsrToMessage().toString()){ uri ->
                        sessionManager.setProfilePicUrlUsrTomsg(uri.toString())
                        startActivity(Intent(this, ChatRoomActivity::class.java))
                        // Finish the MainActivity
                        finish() // This finishes the MainActivity
                    }
                } else {
                    // Handle the error case if chatRoomId is null
                    Log.w("TAG", "Failed to retrieve or create chatroom")
                }
            }
        }

        fun openTaskActivity(){
            startActivity(Intent(this, TaskActivity::class.java))
            finish()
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