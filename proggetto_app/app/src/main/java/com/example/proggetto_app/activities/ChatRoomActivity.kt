package com.example.proggetto_app.activities

import ChatFragment
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proggetto_app.R
import com.example.proggetto_app.fragments.ChatRoomFragment
import com.example.proggetto_app.models.db.Chat

class ChatRoomActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    private lateinit var ch : Chat
    private lateinit var chatFragment: ChatRoomFragment  // Fragment reference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_room)
        sessionManager = SessionManager(this)
        ch = Chat()
        val msgInput: EditText = findViewById(R.id.chat_message_input)
        val sendBtn: ImageButton = findViewById(R.id.message_send_btn)
        // Dynamically add the fragment
        if (savedInstanceState == null) {
            openChatFragment()
        }

        val backbtn: ImageButton = findViewById(R.id.back_btn)
        val labelUsername: TextView = findViewById(R.id.other_username)
        labelUsername.text = sessionManager.getNameUsrToMessage()




        //quando apre la schermata carico tutti i messaggio della chat

        if (sessionManager.getloadChat() == false){
            ch.listenForMessages(this, sessionManager.getChatRoomId().toString()) { result ->
                // Handle the result (the received message(s))
                if (true) {
                    // Handle error case
                    chatFragment.onNewMessage(result.text, result.whichUser, result.timestamp)
                    Log.d("listenMsg", "New messages: ${result.text}")
                } else {
                    // Handle the new messages

                    Log.e("listenMsg", "errore")
                    // For example, update the chat fragment

                }
            }
            sessionManager.setloadChat(true)
        }



        sendBtn.setOnClickListener {
            val messageText = msgInput.text.toString()
            if (messageText.isNotEmpty()) {
                val senderUsername = sessionManager.getUsername().toString()
                val receiverUsername = sessionManager.getNameUsrToMessage().toString()
                val currentTimestamp = System.currentTimeMillis()

                // Notify UI immediately (optimistic update)
                chatFragment.onNewMessage(messageText, true, currentTimestamp)

                // Write to database
                ch.writeMsgOnDb(senderUsername, receiverUsername, messageText) { isSuccessful ->
                    if (isSuccessful) {
                        msgInput.text.clear()
                        Toast.makeText(this, "Message Sent", Toast.LENGTH_SHORT).show()

                        // Optional: Listen for new messages
                        /*ch.listenForLastMessages(sessionManager.getChatRoomId().toString()) { result ->
                            if (result.text.isNotEmpty()) {
                                chatFragment.onNewMessage(result.text, false, result.timestamp)
                            }
                        }*/
                    } else {
                        Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
                        // You might want to undo the optimistic update here
                    }
                }
            } else {
                Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show()
            }
        }

        backbtn.setOnClickListener {
            sessionManager.clearChatUsername()
            sessionManager.clearChatRoomId()
            sessionManager.clearloadChat()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }


    }

    fun openChatFragment(){
        //Log.d("chatfragment", "sono qui")
        // Create ChatFragment instance
        chatFragment = ChatRoomFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, chatFragment)
            .addToBackStack(null)  // Add to back stack to handle back navigation
            .commit()
    }
}
