# The Play review KTX helpers mention an annotation from Play services that the app does not ship.
# It is only an annotation, never loaded at run time, so R8 may ignore that it is missing.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
