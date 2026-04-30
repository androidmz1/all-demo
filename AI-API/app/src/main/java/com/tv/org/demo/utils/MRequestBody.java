package com.tv.org.demo.utils;

import android.util.Log;

import com.google.gson.Gson;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.RequestBody;

/**
 * Created by mz on 2020/6/28.
 */

public class MRequestBody {
    private static String body = "";

    public static RequestBody getRequestBody(HashMap<String, String> hashMap) {
        String json = "";
        if (hashMap != null && hashMap.size() > 0) {
            json = new Gson().toJson(hashMap);
        }
        body = json.toString();
        Log.i("body:",body);
        String s = isStrNull(json.toString()) ? "{}" : json.toString();
        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), s);
        return requestBody;
    }

    public static boolean isStrNull(String str) {
        return str == null || "".equals(str) || "null".equals(str);
    }
    public static RequestBody getRequestBodyObj(Map<String, Object> hashMap) {
        String json = "";
        if (hashMap != null && hashMap.size() > 0) {
            json = new Gson().toJson(hashMap);
        }
        body = json.toString();
        Log.i("htmlStr-body",body+"");
        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), json.toString());
        return requestBody;
    }

    public static String toBody() {
        return body;
    }


//    public HashMap<String, String> login(String xxx) {
//        HashMap<String, String> hashMap = new HashMap<>();
//        hashMap.put("参数1", xxx);
//        hashMap.put("参数2", xxx);
//        hashMap.put("参数3", xxx);
//        hashMap.put("参数4", xxx);
//        hashMap.put("参数5", xxx);
//        hashMap.put("参数6", xxx);
//        return hashMap;
//    }

    //        StringBuffer data = new StringBuffer();
//        if (hashMap != null && hashMap.size() > 0) {
//            Iterator iter = hashMap.entrySet().iterator();
//            while (iter.hasNext()) {
//                Map.Entry entry = (Map.Entry) iter.next();
//                Object key = entry.getKey();
//                Object val = entry.getValue();
//                data.append(key).append("=").append(val).append("&");
//            }
//        }
//        String jso = data.substring(0, data.length() - 1);

//    @POST("xxxxxxx")
//    Observable<Object> login(@Body RequestBody requestBody);


//    if (throwable instanceof HttpException){
//        ResponseBody body = ((HttpException) throwable).response().errorBody();
//        try {
//            Log.i(TAG, "onFailure: "+body.string());
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }


    public static Map<String, RequestBody> getFormDataRequestFile(Map<String, File> hashMap) {
        Map<String, RequestBody> requestBodyMap = new HashMap<>();
        for (String key : hashMap.keySet()) {
            RequestBody requestBody = RequestBody.create(MediaType.parse("multipart/form-data"),
                    hashMap.get(key).getName() == null ? "" : hashMap.get(key).getAbsolutePath());
            requestBodyMap.put(key, requestBody);
        }
        return requestBodyMap;
    }
}
