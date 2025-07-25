package com.example.proggetto_app.activities
import FriendRequestsFragment
import PageAdapter
import android.Manifest
import android.app.ActivityManager
import android.app.Dialog
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.viewpager.widget.ViewPager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.proggetto_app.R
import com.example.proggetto_app.activities.login.LoginActivity
import com.example.proggetto_app.fragments.ListaAmiciFragment
import com.example.proggetto_app.fragments.MessageListFragment
import com.example.proggetto_app.models.MessageOpenChatBox
import com.example.proggetto_app.models.db.Chat
import com.example.proggetto_app.models.db.SendFriendReq
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import com.google.android.material.tabs.TabLayout
import com.bumptech.glide.Glide
import com.example.proggetto_app.fragments.MakeTaskFragment
import com.example.proggetto_app.fragments.TaskFiniteFragment
import com.example.proggetto_app.fragments.TaskScaduteFragment
import com.example.proggetto_app.models.db.Account
import com.example.proggetto_app.models.db.Premi
import com.example.proggetto_app.services.Listeners
import com.example.proggetto_app.services.NotificationListenerService
import com.example.proggetto_app.services.workers.ExpiredTaskWorker
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * MainActivity - Attività principale dell'applicazione
 *
 * Questa classe gestisce l'interfaccia utente principale dell'app, includendo:
 * - Navigazione tramite ViewPager e TabLayout
 * - Menu laterale (drawer) con opzioni utente
 * - Bottom navigation per azioni rapide
 * - Sistema di notifiche e messaggistica
 * - Gestione delle sessioni utente
 * - Background services per notifiche
 *
 * L'app supporta due tipi di utente: "Utente" e "Caregiver" con interfacce diverse
 */

class MainActivity : AppCompatActivity() {
    // ====== DICHIARAZIONE VARIABILI UI ======

    /** Pulsante menu hamburger per aprire il drawer laterale */
    private lateinit var burgerMenu : ImageButton

    /** Pulsante per gestire lo stato delle notifiche */
    private lateinit var buttonNotfication : ImageButton

    /** Layout drawer per il menu laterale */
    private lateinit var drawerLayout : DrawerLayout

    /** Label che mostra l'username nel menu burger */
    private lateinit var labelUsernameBurger: TextView

    /** Label che mostra l'email nel menu burger */
    private lateinit var labelEmailBurger: TextView

    /** ImageView per la foto profilo */
    private lateinit var profilePic : ImageView

    // ====== VARIABILI DI STATO ======

    /** Flag per verificare se il menu burger è stato inizializzato */
    private var isBurgerMenuInitialized = false

    /** Gestore delle sessioni utente */
    private lateinit var sessionManager: SessionManager

    /** Istanza per gestire le richieste di amicizia */
    private lateinit var notification: SendFriendReq

    /** Lista delle chat aperte dall'utente */
    var openChats: MutableList<MessageOpenChatBox> = mutableListOf()

    /** Istanza per la gestione delle chat */
    private lateinit var ch : Chat

    /** Receiver per gestire i broadcast delle notifiche */
    private lateinit var notificationReceiver: BroadcastReceiver

    /** Gestore dei listener per eventi real-time */
    private lateinit var listeners: Listeners



    /**
     * Metodo chiamato alla creazione dell'activity
     * Inizializza tutti i componenti UI e i servizi necessari
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)
        notification = SendFriendReq()
        listeners = Listeners(this)

        // Verifica validità della sessione utente
        if (!sessionManager.isValidSession()) {
            redirectToLogin()
            return
        }

        setContentView(R.layout.activity_main)


        val viewPager = findViewById<ViewPager>(R.id.viewPager)
        val adapter = PageAdapter(supportFragmentManager, this)
        viewPager.adapter = adapter

        // Carica indice pagina
        sessionManager = SessionManager(this)
        val savedPage = sessionManager.getPageIndex()
        viewPager.currentItem = savedPage

        // Salva nuovo indice
        viewPager.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}

            override fun onPageSelected(position: Int) {
                sessionManager.setPageIndex(position)
            }

            override fun onPageScrollStateChanged(state: Int) {}
        })

        if (sessionManager.getUserType() == "Utente"){

                Premi().rimuoviPremiScaduti(sessionManager.getUsername().toString() , Date(),
                onComplete = { count ->
                    Log.d("Premi", "Rimossi $count premi scaduti.")
                },
                onFailure = { e ->
                    Log.e("Premi", "Errore: ${e.message}")
                }
            )




            Account().getAmicoUsername(sessionManager.getUsername().toString(),
                onSuccess = { amicoUsername ->
                    Log.d("Amico", "Username amico: $amicoUsername")
                    sessionManager.setUsernameCaregiver(amicoUsername)
                },
                onFailure = { error ->
                    Log.e("Errore", "Errore durante la ricerca: ${error.message}")
                }
            )

        }



        ch = Chat()
        val username = sessionManager.getUsername()
        if (username != null) {
            ch.getAllOpenedChat(this, username) { chat ->
                sessionManager.updateOpenChat(chat)
                openChats.add(chat)
                adapter.openedChatFragment.updateChatList()
            }
        } else {
            Log.e("MainActivity", "Username nullo, impossibile caricare le chat")
            redirectToLogin()
            return
        }


        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        tabLayout.setupWithViewPager(viewPager)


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

        //------WORKER PER LE TASK SCADUTE
        val workRequest = PeriodicWorkRequestBuilder<ExpiredTaskWorker>(
            15, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "ExpiredTaskChecker",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )


        burgerMenu.setOnClickListener {
            val navigationView: NavigationView = findViewById(R.id.nav_view)
            drawerLayout.openDrawer(GravityCompat.START)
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
                    val makeTaskFragment = MakeTaskFragment()
                    openFragment(makeTaskFragment, hideActivityLayout = true)
                    true
                }

                R.id.nav_premi -> {
                    Toast.makeText(this, "Premi selezionato", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, PremiActivity::class.java))
                    finish()
                    true
                }

                else -> false
            }
        }
        getFCMToken()
        setupNotificationListeners()

    }
    private fun setupNotificationListeners() {
        // Richiedi permessi per Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    123
                )
                return
            }
        }

        // Avvia il servizio in background
        val username = sessionManager.getUsername()
        if (!username.isNullOrEmpty()) {
            Log.d("MainActivity", "Starting background service for user: $username")
            NotificationListenerService.startListening(this, username)
            setupListeners()
        } else {
            Log.w("MainActivity", "Username is null or empty, cannot start service")
        }
    }

    // Gestisci la risposta alla richiesta di permessi
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            123 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("MainActivity", "Notification permission granted")
                    // Permesso concesso, avvia il servizio
                    val username = sessionManager.getUsername()
                    if (!username.isNullOrEmpty()) {
                        NotificationListenerService.startListening(this, username)
                    }
                } else {
                    Log.w("MainActivity", "Notification permission denied")
                    // Permesso negato, gestisci di conseguenza
                    // Potresti mostrare un dialogo che spiega perché il permesso è necessario
                }
            }
        }
    }

    private fun setupListeners() {


        val username = sessionManager.getUsername()

        // CONTROLLA se il servizio è già attivo
        if (!isServiceRunning()) {
            NotificationListenerService.startListening(this, username.toString())
            Log.d("MainActivity", "Service started")
        } else {
            Log.d("MainActivity", "Service already running")
        }
        if (!username.isNullOrEmpty()) {
            Log.d("MainActivity", "Setting up listeners for user: $username")
            listeners.setupFriendRequestListener(username)
            listeners.setupFriendAcceptedListener(username)
            listeners.setupMessageListenerOptimized(username)

            if (sessionManager.getUserType().toString() == "Utente"){
                listeners.setupUserTasksListener(username)
            }else{
                listeners.setupCaregiverTasksStatusListener(username)
                listeners.setupImageTaskListener(username)
            }
        }
    }

    private fun isServiceRunning(): Boolean {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (service in manager.getRunningServices(Integer.MAX_VALUE)) {
            if (NotificationListenerService::class.java.name == service.service.className) {
                return true
            }
        }
        return false
    }

    private fun stopNotificationService() {
        Log.d("MainActivity", "Stopping notification service")
        NotificationListenerService.stopListening(this)
    }
    // Controlla se le notifiche sono abilitate
    private fun areNotificationsEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.areNotificationsEnabled()
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }
    }

    // NUOVO: Metodo per verificare se tutti i listener sono attivi
    private fun checkListenerStatus() {
        val username = sessionManager.getUsername()
        if (!username.isNullOrEmpty()) {
            Log.d("MainActivity", "Checking listener status for user: $username")

            // Verifica se le notifiche sono abilitate
            if (!areNotificationsEnabled()) {
                Log.w("MainActivity", "Notifications are disabled")
                // Potresti mostrare un dialogo per chiedere all'utente di abilitare le notifiche
            }

            // Log per debug
            Log.d("MainActivity", "All listeners should be active for: $username")
        }
    }


    override fun onDestroy() {
        super.onDestroy()

        // Rimuovi i listener locali per evitare memory leaks
        listeners.removeAllListeners()

        // Il servizio continuerà a funzionare in background
        // Se vuoi fermare il servizio quando l'app viene chiusa, decommentare la riga sotto:
        // NotificationListenerService.stopListening(this)

        Log.d("MainActivity", "Activity destroyed, local listeners removed, background service continues")
    }

    // NUOVO: Metodo da chiamare al logout per pulire tutto



    //apre menu di lato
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
                    // Torna alla vista principale
                    restoreMainView()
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
                R.id.menu_task_finite -> {
                    Log.d("MenuDebug", "Friend Request Clicked")
                    Toast.makeText(this, "Task Finite Clicked", Toast.LENGTH_SHORT).show()
                    val taskFiniteFragment = TaskFiniteFragment()
                    openFragment(taskFiniteFragment, hideActivityLayout = true)
                }
                R.id.menu_task_scadute -> {
                    Log.d("MenuDebug", "Friend Request Clicked")
                    Toast.makeText(this, "Task Scadute Clicked", Toast.LENGTH_SHORT).show()
                    val taskScaduteFragment = TaskScaduteFragment()
                    openFragment(taskScaduteFragment, hideActivityLayout = true)
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true // Restituisce true per segnare l'azione come gestita
        }
    }

    //apre il fragment selezionato
    fun openFragment(fragment: Fragment, hideActivityLayout: Boolean = false) {
        val fragmentContainer = findViewById<FrameLayout>(R.id.fragment_container)
        val viewPager = findViewById<ViewPager>(R.id.viewPager)

        if (hideActivityLayout) {
            // Nascondi il layout principale e mostra il container del fragment
            setVisibility(hideMainLayout = true)
            fragmentContainer.visibility = View.VISIBLE
            viewPager.visibility = View.GONE
        } else {
            // Mostra il layout principale e nascondi il container del fragment
            setVisibility(hideMainLayout = false)
            fragmentContainer.visibility = View.GONE
            viewPager.visibility = View.VISIBLE
        }

        // Aggiungi la transazione del fragment
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(fragment.javaClass.simpleName)  // Usa un tag più significativo
            .commit()
    }

    //nasconda la visibilta dopo apertura fragment
    fun setVisibility(hideMainLayout: Boolean) {
        val texviewTitle = findViewById<TextView>(R.id.textView_nome_app)
        val tableRow = findViewById<TableRow>(R.id.tableRow)
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        if (hideMainLayout) {
            // Nascondi gli elementi dell'UI principale
            tableRow.visibility = View.GONE
            tabLayout.visibility = View.GONE
            bottomNavigation.visibility = View.GONE
            texviewTitle.visibility = View.GONE
        } else {
            // Ripristina la visibilità degli elementi
            tableRow.visibility = View.VISIBLE
            tabLayout.visibility = View.VISIBLE
            bottomNavigation.visibility = View.VISIBLE
            texviewTitle.visibility = View.VISIBLE
        }
    }

    // Funzione di utilità per tornare alla vista principale
    fun restoreMainView() {
        // Rimuovi tutti i fragment dal back stack
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        // Ripristina la visibilità del layout principale
        setVisibility(hideMainLayout = false)

        val fragmentContainer = findViewById<FrameLayout>(R.id.fragment_container)
        val viewPager = findViewById<ViewPager>(R.id.viewPager)

        fragmentContainer.visibility = View.GONE
        viewPager.visibility = View.VISIBLE
    }

    // Override del metodo onBackPressed per gestire la navigazione
    override fun onBackPressed() {
        when {
            drawerLayout.isDrawerOpen(GravityCompat.START) -> {
                // Se il drawer è aperto, chiudilo
                drawerLayout.closeDrawer(GravityCompat.START)
            }
            supportFragmentManager.backStackEntryCount > 0 -> {
                // Se ci sono fragment nel back stack, torna indietro
                supportFragmentManager.popBackStack()

                // Se è l'ultimo fragment, ripristina la vista principale
                if (supportFragmentManager.backStackEntryCount == 1) {
                    restoreMainView()
                }
            }
            else -> {
                // Comportamento normale del back button
                super.onBackPressed()
            }
        }
    }


    //mette i dati nelle label del burger menu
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


    //apre fragment degli utenti a cui messagioare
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

    //token per le notifihcw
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

    private fun handleNotificationIntent() {
        intent?.let { intent ->
            when {
                intent.getBooleanExtra("open_friend_requests", false) -> {
                    val senderName = intent.getStringExtra("sender_name")
                    Log.d("MainActivity", "Opening friend requests from notification, sender: $senderName")
                    // Apri la schermata delle richieste di amicizia
                    val friendRequestFragment = FriendRequestsFragment()
                    openFragment(friendRequestFragment, hideActivityLayout = true)
                }
                intent.getBooleanExtra("open_messages", false) -> {
                    val senderName = intent.getStringExtra("sender_name")
                    Log.d("MainActivity", "Opening messages from notification, sender: $senderName")
                    // Apri la schermata dei messaggi
                    selectUserToMsg()
                }
            }
        }
    }

    fun mostraPosizione(){
        startActivity(Intent(this, MapsActivity::class.java))
        finish()
    }


    //apre la chatorrm
    fun createChatRoom(user1: String, user2: String) {
        val ch = Chat()
        ch.createChatRoomDb(user1, user2, this) { chatRoomId ->
            if (chatRoomId != null) {
                Log.d("TAG", "Chatroom ID: $chatRoomId")
                sessionManager.setChatRoomId(chatRoomId)
                ch.getUserPfpUri(sessionManager.getNameUsrToMessage().toString()){ uri ->
                    sessionManager.setProfilePicUrlUsrTomsg(uri.toString())
                    startActivity(Intent(this, ChatRoomActivity::class.java))
                    finish()
                }
            } else {
                // Handle the error case if chatRoomId is null
                Log.w("TAG", "Failed to retrieve or create chatroom")
            }
        }
    }



    // Handle the logout logic
    fun logout() {
        sessionManager.clearSession()
        // Ferma tutti i listener
        listeners.removeAllListeners()
        NotificationListenerService.stopListening(this)

        // Ferma il servizio in background
        NotificationListenerService.stopListening(this)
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
