package com.baverika.rpasswordmanager.autofill

import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.widget.RemoteViews
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.service.autofill.Dataset
import android.service.autofill.FillContext
import android.content.Intent
import android.app.PendingIntent
import android.content.Context
import com.baverika.rpasswordmanager.R

class RPasswordAutofillService : AutofillService() {

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: android.os.CancellationSignal,
        callback: FillCallback
    ) {
        // TODO: Future — fetch matching credentials from vault DB
        val fillResponse = FillResponse.Builder().build()
        callback.onSuccess(fillResponse)
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // TODO: Capture credentials when user submits sign-up/login forms
        callback.onSuccess()
    }
}
