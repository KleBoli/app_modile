package com.example.proggetto_app.activities

import android.content.Context
import android.content.SharedPreferences
import com.example.proggetto_app.models.AssignedTask
import com.example.proggetto_app.models.MessageOpenChatBox
import com.example.proggetto_app.models.SottoTask
import com.example.proggetto_app.models.Statistica
import com.google.common.reflect.TypeToken
import com.google.gson.Gson
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * SessionManager gestisce la persistenza dei dati utente e delle preferenze
 * usando SharedPreferences.
 *
 * Funzioni principali:
 * - Gestione stato di login e dati base utente (email, username, tipo utente, password).
 * - Memorizzazione e recupero di oggetti complessi come AssignedTask, SottoTask, Statistica.
 * - Gestione chat (apertura chat, ID chat room, messaggi recenti).
 * - Gestione preferenze notifiche e immagini profilo.
 * - Gestione flag e dati temporanei legati alla navigazione e modifica task.
 *
 * Utilizza Gson per serializzare/deserializzare oggetti complessi.
 */


class SessionManager(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

    val chatPrefs = context.getSharedPreferences("ChatPrefs", Context.MODE_PRIVATE)


    companion object {
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        private const val KEY_USER_EMAIL = "userEmail"
        private const val KEY_USER_TYPE = "userType"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_USERNAME_CAREGIVER = "usernameCaregiver"
        private const val KEY_USERNAME_RECEIVER = "usernameReceiver"
        private const val KEY_LAST_CHECKED_TIME = "lastCheckedTime"
        private const val KEY_USERNAME_USER_TO_MESSAGE = "messageUser"
        private const val KEY_CHATROOM_ID = "chatRoomId"
        private const val KEY_LOAD_CHAT = "loadChat"
        private const val KEY_OPENED_CHAT = "openChat"
        private const val KEY_OPENED_CHAT_LIST = "openedChatList"
        private const val KEY_PROFILE_PIC_URL = "profilePicUrl"
        private const val KEY_PROFILE_PIC_URL_USR_TO_MSG = "profilePicUrlUsrToMsg"
        private const val KEY_NOTIFICATIONS_ENABLED = "notificationsEnabled"
        private const val KEY_GET_TASK = "assignedTask"
        private const val KEY_PAGE_INDEX = "pageIndex"
        private const val KEY_FLAG_MODIFY_TASK = "flagModifyTask"
        private const val KEY_RADIO_BTN_SOTTOATTIVITA = "rdoBtnSottoA"
        private const val KEY_LOAD_SOTTO_TASK = "loadSottoTask"
        private const val KEY_SINGLE_SOTTO_TASK = "singleSottoTask"
        private const val KEY_PIC_SOTTO_TASK = "picSottotask"
        private const val KEY_TASK_FINITE = "taskFinite"
        private const val KEY_TASK_SCADUTE = "taskScadute"
        private const val KEY_SINGLE_STAT = "singleStat"
        private const val COMING_FROM_TASK_FINTIA = "finta"
        private const val COMING_FROM_TASK_SCADUTA = "scaduta"
    }

    fun saveOpenChats(list: List<MessageOpenChatBox>) {
        val gson = Gson()
        val json = gson.toJson(list)
        chatPrefs.edit().putString(KEY_OPENED_CHAT_LIST, json).apply()
    }

    fun loadOpenChats(): MutableList<MessageOpenChatBox> {
        val json = chatPrefs.getString(KEY_OPENED_CHAT_LIST, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<MessageOpenChatBox>>() {}.type
        return Gson().fromJson(json, type)
    }

    fun updateOpenChat(newChat: MessageOpenChatBox) {
        val chats = loadOpenChats()
        val existing = chats.find { it.username == newChat.username }
        if (existing != null) {
            existing.lastMessage = newChat.lastMessage
            existing.time = newChat.time
        } else {
            chats.add(newChat)
        }
        saveOpenChats(chats)
    }

    // Simplified version (drops nanoseconds)
    fun setLastCheckedTime(time: LocalDateTime) {
        val seconds = time.atZone(ZoneId.systemDefault()).toEpochSecond()
        sharedPreferences.edit()
            .putLong(KEY_LAST_CHECKED_TIME, seconds)
            .apply()
    }

    fun getLastCheckedTime(): LocalDateTime {
        val seconds = sharedPreferences.getLong(KEY_LAST_CHECKED_TIME, 0L)
        return if (seconds > 0) {
            Instant.ofEpochSecond(seconds)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
        } else {
            LocalDateTime.now()
        }
    }
    // Set login status
    fun setLoggedIn(isLoggedIn: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
    }

    // Check if user is logged in
    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    // Set user email
    fun setUserEmail(email: String) {
        sharedPreferences.edit().putString(KEY_USER_EMAIL, email).apply()
    }

    // Get user email
    fun getUserEmail(): String? {
        return sharedPreferences.getString(KEY_USER_EMAIL, null)
    }

    // Set user type
    fun setUserType(userType: String) {
        sharedPreferences.edit().putString(KEY_USER_TYPE, userType).apply()
    }

    // Get user type
    fun getUserType(): String? {
        return sharedPreferences.getString(KEY_USER_TYPE, null)
    }

    // Set username
    fun setUsername(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME, username).apply()
    }

    fun setUsernameReceiver(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME_RECEIVER, username).apply()
    }

    // Get username
    fun getUsername(): String? {
        return sharedPreferences.getString(KEY_USERNAME, null)
    }

    fun setUsernameCaregiver(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME_CAREGIVER, username).apply()
    }

    // Get username
    fun getUsernameCaregiver(): String? {
        return sharedPreferences.getString(KEY_USERNAME_CAREGIVER, null)
    }

    fun getPassword(): String? {
        return sharedPreferences.getString(KEY_PASSWORD, null)
    }

    fun setPassword(username: String) {
        sharedPreferences.edit().putString(KEY_PASSWORD, username).apply()
    }

    // Clear all session data (for logout)
    fun clearSession() {
        sharedPreferences.edit().clear().apply()
        chatPrefs.edit().clear().apply()
        clearProfilePicUrl()
    }

    // Check if we have a valid session
    fun isValidSession(): Boolean {
        return isLoggedIn() && getUserEmail() != null && getUserType() != null
    }

    fun getUserNameReceiver(): String?{
        return sharedPreferences.getString(KEY_USERNAME_RECEIVER, null)
    }

    fun getNameUsrToMessage(): String?{
        return sharedPreferences.getString(KEY_USERNAME_USER_TO_MESSAGE, null)
    }

    fun setNameUsrToMessage(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME_USER_TO_MESSAGE, username).apply()
    }

    fun clearChatUsername(){
        sharedPreferences.edit().remove(KEY_USERNAME_USER_TO_MESSAGE).apply()
    }

    fun setChatRoomId(id : String){
        sharedPreferences.edit().putString(KEY_CHATROOM_ID, id).apply()
    }

    fun getChatRoomId(): String?{
        return sharedPreferences.getString(KEY_CHATROOM_ID, null)
    }

    fun clearChatRoomId(){
        sharedPreferences.edit().remove(KEY_CHATROOM_ID).apply()
    }

    fun setloadChat(flag: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_LOAD_CHAT, flag).apply()
    }

    fun getloadChat(): Boolean {
        return sharedPreferences.getBoolean(KEY_LOAD_CHAT, false)
    }

    fun clearloadChat(){
        sharedPreferences.edit().remove(KEY_LOAD_CHAT).apply()
    }

    fun setShouldLoadChat(shouldLoad: Boolean) {
        sharedPreferences.edit().putBoolean("SHOULD_LOAD_CHAT", shouldLoad).apply()
    }

    fun shouldLoadChat(): Boolean {
        return sharedPreferences.getBoolean("SHOULD_LOAD_CHAT", false)
    }

    fun setProfilePicUrl(url: String) {
        sharedPreferences.edit().putString(KEY_PROFILE_PIC_URL, url).apply()
    }

    fun getProfilePicUrl(): String? {
        return sharedPreferences.getString(KEY_PROFILE_PIC_URL, null)
    }

    fun clearProfilePicUrl() {
        sharedPreferences.edit().remove(KEY_PROFILE_PIC_URL).apply()
    }

    fun setTask(task: AssignedTask) {
        val gson = Gson()
        val json = gson.toJson(task)
        sharedPreferences.edit().putString(KEY_GET_TASK, json).apply()
    }


    fun getTask(): AssignedTask? {
        val json = sharedPreferences.getString(KEY_GET_TASK, null)
        return if (json != null) Gson().fromJson(json, AssignedTask::class.java) else null
    }


    fun clearTask() {
        sharedPreferences.edit().remove(KEY_GET_TASK).apply()
    }


    fun setProfilePicUrlUsrTomsg(url: String) {
        sharedPreferences.edit().putString(KEY_PROFILE_PIC_URL_USR_TO_MSG, url).apply()
    }

    fun getProfilePicUrlUsrTomsg(): String? {
        return sharedPreferences.getString(KEY_PROFILE_PIC_URL_USR_TO_MSG, null)
    }

    fun clearProfilePicUrlUsrTomsg() {
        sharedPreferences.edit().remove(KEY_PROFILE_PIC_URL_USR_TO_MSG).apply()
    }

    fun setNotificationEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun isNotificationEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true) // true di default
    }

    fun clearNotificationSetting() {
        sharedPreferences.edit().remove(KEY_NOTIFICATIONS_ENABLED).apply()
    }

    fun setPageIndex(index: Int) {
        sharedPreferences.edit().putInt(KEY_PAGE_INDEX, index).apply()
    }

    fun getPageIndex(): Int {
        return sharedPreferences.getInt(KEY_PAGE_INDEX, 0) // Default is 0
    }

    fun clearPageIndex() {
        sharedPreferences.edit().remove(KEY_PAGE_INDEX).apply()
    }


    fun setFlagModifyTask(value : Int){
        sharedPreferences.edit().putInt(KEY_FLAG_MODIFY_TASK, value).apply()
    }

    fun getFlagModifyTask() : Int{
        return sharedPreferences.getInt(KEY_FLAG_MODIFY_TASK, 0)
    }

    fun setRadioBtnSottoA(flag: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_RADIO_BTN_SOTTOATTIVITA, flag).apply()
    }

    // Check if user is logged in
    fun getRadioBtnSottoA(): Boolean {
        return sharedPreferences.getBoolean(KEY_RADIO_BTN_SOTTOATTIVITA, false)
    }

    fun clearRadioBtnSottoA() {
        sharedPreferences.edit().remove(KEY_RADIO_BTN_SOTTOATTIVITA).apply()
    }

    fun setSottoTasks(sottotask: List<SottoTask>) {
        val gson = Gson()
        val json = gson.toJson(sottotask)
        sharedPreferences.edit().putString(KEY_LOAD_SOTTO_TASK, json).apply()
    }


    // Check if user is logged in
    fun getSottoTasks(): List<SottoTask>? {
        val json = sharedPreferences.getString(KEY_LOAD_SOTTO_TASK, null)
        return if (json != null) {
            val type = object : TypeToken<List<SottoTask>>() {}.type
            Gson().fromJson(json, type)
        } else {
            null
        }
    }


    fun clearLoadSottoTask() {
        sharedPreferences.edit().remove(KEY_LOAD_SOTTO_TASK).apply()
    }

    fun getSingleSottoTask(): SottoTask? {
        val json = sharedPreferences.getString(KEY_SINGLE_SOTTO_TASK, null)
        return if (json != null) Gson().fromJson(json, SottoTask::class.java) else null
    }

    fun setSingleSottoTask(sottoTask: SottoTask) {
        val gson = Gson()
        val json = gson.toJson(sottoTask)
        sharedPreferences.edit().putString(KEY_SINGLE_SOTTO_TASK, json).apply()
    }

    fun clearSingleSottoTask() {
        sharedPreferences.edit().remove(KEY_SINGLE_SOTTO_TASK).apply()
    }

    fun setImageUrlSottoTask(url: String) {
        sharedPreferences.edit().putString(KEY_PIC_SOTTO_TASK, url).apply()
    }

    fun getImageUrlSottoTask(): String? {
        return sharedPreferences.getString(KEY_PIC_SOTTO_TASK, null)
    }

    fun clearImageUrlSottoTask() {
        sharedPreferences.edit().remove(KEY_PIC_SOTTO_TASK).apply()
    }

    fun getSingleStat(): Statistica? {
        val json = sharedPreferences.getString(KEY_SINGLE_STAT, null)
        return if (json != null) Gson().fromJson(json, Statistica::class.java) else null
    }

    fun setSingleSingleStat(stat: Statistica) {
        val gson = Gson()
        val json = gson.toJson(stat)
        sharedPreferences.edit().putString(KEY_SINGLE_STAT, json).apply()
    }

    fun clearSingleSingleStat() {
        sharedPreferences.edit().remove(KEY_SINGLE_STAT).apply()
    }


    fun setComingFromFinto(flag: Boolean) {
        sharedPreferences.edit().putBoolean(COMING_FROM_TASK_FINTIA, flag).apply()
    }

    // Check if user is logged in
    fun getComingFromFinto(): Boolean {
        return sharedPreferences.getBoolean(COMING_FROM_TASK_FINTIA, false)
    }

    fun clearComingFromFinto() {
        sharedPreferences.edit().remove(COMING_FROM_TASK_FINTIA).apply()
    }

    fun setComingFromScaduta(flag: Boolean) {
        sharedPreferences.edit().putBoolean(COMING_FROM_TASK_SCADUTA, flag).apply()
    }

    // Check if user is logged in
    fun getComingFromScaduta(): Boolean {
        return sharedPreferences.getBoolean(COMING_FROM_TASK_SCADUTA, false)
    }

    fun clearComingFromScaduta() {
        sharedPreferences.edit().remove(COMING_FROM_TASK_SCADUTA).apply()
    }

    fun setFcmToken(token: String) {
        val editor = sharedPreferences.edit()
        editor.putString("fcm_token", token)
        editor.apply()
    }

    fun getFcmToken(): String? {
        return sharedPreferences.getString("fcm_token", null)
    }


} 