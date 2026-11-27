package com.julesmeister.tipid.core.auth

/*
 * Public Cognito identifiers only. The Android app client has no secret,
 * and no AWS credentials are ever shipped in the app.
 */
object CognitoConfig {
    const val REGION = "ap-southeast-1"
    const val USER_POOL_ID = "ap-southeast-1_36E2rLAc6"
    const val CLIENT_ID = "6210034sbojv4bsj5nh3g7lmkq"
    const val ENDPOINT = "https://cognito-idp.ap-southeast-1.amazonaws.com/"
}
