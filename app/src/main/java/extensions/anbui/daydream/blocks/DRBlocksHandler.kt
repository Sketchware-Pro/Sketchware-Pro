package extensions.anbui.daydream.blocks

import extensions.fora2323.daygreen.blocks.IDBlockShizuku

object DRBlockHandler {
    @JvmStatic
    fun addBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        addViewBlocks(arrayList)
        addStringBlocks(arrayList)
        addStringOperatorBlocks(arrayList)
        addSharedPreferencesBlocks(arrayList)
        addBasicComponentBlocks(arrayList)
        addIntentPutExtraBlocks(arrayList)
        IDBlockShizuku.addBlocks(arrayList)
    }

    @JvmStatic
    fun addViewBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        var hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "setBackgroundResource"
        hashMap["type"] = " "
        hashMap["code"] = "%s.setBackgroundResource(R.drawable.%s);"
        hashMap["color"] = "#4A6CD4"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.view setBackgroundResource %m.drawable"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "customViewBinding"
        hashMap["type"] = "v"
        hashMap["code"] = "_bindCustomView_%s()"
        hashMap["color"] = "#4A6CD4"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "CustomView %m.customViewBinding"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "inflateCustomViewBinding"
        hashMap["type"] = " "
        hashMap["code"] = "%s.addView(_bindCustomView_%s(%s, false));"
        hashMap["color"] = "#4A6CD4"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.view addView CustomView %m.customViewBinding with parent %m.view"
        arrayList.add(hashMap)
    }

    @JvmStatic
    fun addStringBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        var hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "concatenateVarString"
        hashMap["type"] = " "
        hashMap["code"] = "%s += %s;"
        hashMap["color"] = "#EE7D16"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.varStr append %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "setVarStringWithCondition"
        hashMap["type"] = "s"
        hashMap["code"] = "(%s) ? %s : %s"
        hashMap["color"] = "#EE7D16"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "if %b then %s else %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "varStringIsEmpty"
        hashMap["type"] = "b"
        hashMap["code"] = "%s.isEmpty()"
        hashMap["color"] = "#EE7D16"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.varStr isEmpty"
        arrayList.add(hashMap)
    }

    @JvmStatic
    fun addStringOperatorBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        val hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "stringIsEmpty"
        hashMap["type"] = "b"
        hashMap["code"] = "%s.isEmpty()"
        hashMap["color"] = "#5CB722"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%s isEmpty"
        arrayList.add(hashMap)
    }

    @JvmStatic
    fun addSharedPreferencesBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        var hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "getStringSharedPreferences"
        hashMap["type"] = "s"
        hashMap["code"] = "%s.getString(%s, %s)"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file getString key %s defaultValue %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "putStringSharedPreferences"
        hashMap["type"] = " "
        hashMap["code"] = "%s.edit().putString(%s, %s).apply();"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file putString key %s value %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "getBooleanSharedPreferences"
        hashMap["type"] = "b"
        hashMap["code"] = "%s.getBoolean(%s, %s)"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file getBoolean key %s defaultValue %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "putBooleanSharedPreferences"
        hashMap["type"] = " "
        hashMap["code"] = "%s.edit().putBoolean(%s, %s).apply();"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file putBoolean key %s value %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "getIntSharedPreferences"
        hashMap["type"] = "d"
        hashMap["code"] = "%s.getInt(%s, %s)"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file getInt key %s defaultValue %d"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "putIntSharedPreferences"
        hashMap["type"] = " "
        hashMap["code"] = "%s.edit().putInt(%s, (int) %s).apply();"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.file putInt key %s value %d"
        arrayList.add(hashMap)
    }

    @JvmStatic
    fun addBasicComponentBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        var hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "intentGetBoolean"
        hashMap["type"] = "b"
        hashMap["code"] = "getIntent().getBooleanExtra(%s, false)"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "Activity getExtra key %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "intentGetDouble"
        hashMap["type"] = "d"
        hashMap["code"] = "getIntent().getDoubleExtra(%s, 0.0)"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "Activity getExtra key %s"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "dialogConvertToMaterial3"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.dialog convert to Material 3"
        hashMap["imports"] = "com.google.android.material.dialog.MaterialAlertDialogBuilder\nandroidx.appcompat.app.AlertDialog"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "dialogSetCustomViewBinding"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.setView(_bindCustomView_%2\$s());"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.dialog setCustomViewBinding %m.customViewBinding"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetCustomViewBinding"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.setContentView(_bindCustomView_%2\$s());"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setCustomViewBinding %m.customViewBinding"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetShow"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.show();"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet show"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetDismiss"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.dismiss();"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet dismiss"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetCancelable"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.setCancelable(%2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setCancelable %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetCanceledOnTouchOutside"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.setCanceledOnTouchOutside(%2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setCanceledOnTouchOutside %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetDraggable"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.getBehavior().setDraggable(%2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setDraggable %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetState"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_%2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setState %m.bottomSheetState"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetGetState"
        hashMap["type"] = "d"
        hashMap["code"] = "%1\$s.getBehavior().getState()"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet getState"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetPeekHeight"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.getBehavior().setPeekHeight((int) %2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setPeekHeight %d"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetSetFitToContents"
        hashMap["type"] = " "
        hashMap["code"] = "%1\$s.getBehavior().setFitToContents(%2\$s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet setFitToContents %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetOnDismiss"
        hashMap["type"] = "c"
        hashMap["code"] = "%1\$s.setOnDismissListener(new DialogInterface.OnDismissListener() {\n@Override\npublic void onDismiss(DialogInterface _dialog) {\n%2\$s\n}\n});"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet onDismiss"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "bottomSheetOnStateChanged"
        hashMap["type"] = "c"
        hashMap["code"] = "%1\$s.getBehavior().addBottomSheetCallback(new com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback() {\n@Override\npublic void onStateChanged(@androidx.annotation.NonNull View _bottomSheet, int _newState) {\n%2\$s\n}\n@Override\npublic void onSlide(@androidx.annotation.NonNull View _bottomSheet, float _slideOffset) {\n}\n});"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.bottomsheet onStateChanged"
        arrayList.add(hashMap)
    }

    @JvmStatic
    fun addIntentPutExtraBlocks(arrayList: ArrayList<HashMap<String, Any>>) {
        var hashMap: HashMap<String, Any> = HashMap()
        hashMap["name"] = "intentPutExtraBoolean"
        hashMap["type"] = " "
        hashMap["code"] = "%s.putExtra(%s, %s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.intent putExtra key %s value %b"
        arrayList.add(hashMap)

        hashMap = HashMap()
        hashMap["name"] = "intentPutExtraDouble"
        hashMap["type"] = " "
        hashMap["code"] = "%s.putExtra(%s, (double) %s);"
        hashMap["color"] = "#2CA5E2"
        hashMap["palette"] = "-1"
        hashMap["spec"] = "%m.intent putExtra key %s value %d"
        arrayList.add(hashMap)
    }
}
