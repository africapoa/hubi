package com.africapoa.hubi

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.libraries.identity.googleid.GetGoogleIdOption


class GoogleSignInContract: ActivityResultContract<Unit?, GoogleSignInAccount> (){
    override fun createIntent(context: Context, input: Unit?): Intent {
        val googleIdOption: GetGoogleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
//            .setServerClientId(SERVER_CLIENT_ID)
            .build()

        val gso= GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().build()
        val signInClient = GoogleSignIn.getClient(context, gso)
        return signInClient.signInIntent

    }

    override fun parseResult(resultCode: Int, intent: Intent?):GoogleSignInAccount{
            val task = GoogleSignIn.getSignedInAccountFromIntent(intent)
            return task.result
    }
}
