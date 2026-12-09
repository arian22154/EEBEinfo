package com.eebeinfo.app;

import android.app.Activity;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.Set;

public class FirebaseBridge {
    private final Activity activity;
    private final WebView webView;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private static final Set<String> ALLOWED_COLLECTIONS =
            new HashSet<>(Arrays.asList("resources", "posts", "preferences", "favorites"));

    public FirebaseBridge(Activity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
    }

    private void resolve(String requestId, boolean success, JSONObject data) {
        final String id = JSONObject.quote(requestId == null ? "" : requestId);
        final String payload = JSONObject.quote(data == null ? "{}" : data.toString());
        final String script = "window.EEBEFirebase && window.EEBEFirebase._resolve("
                + id + "," + success + "," + payload + ");";
        activity.runOnUiThread(() -> webView.evaluateJavascript(script, null));
    }

    private void fail(String requestId, Exception error) {
        JSONObject result = new JSONObject();
        try {
            result.put("message", error == null || error.getMessage() == null
                    ? "No se pudo completar la operación." : error.getMessage());
        } catch (JSONException ignored) { }
        resolve(requestId, false, result);
    }

    private JSONObject userData(FirebaseUser user) throws JSONException {
        JSONObject data = new JSONObject();
        data.put("uid", user.getUid());
        data.put("email", user.getEmail() == null ? "" : user.getEmail());
        data.put("displayName", user.getDisplayName() == null ? "" : user.getDisplayName());
        return data;
    }

    private Map<String, Object> jsonToMap(JSONObject object) throws JSONException {
        Map<String, Object> map = new HashMap<>();
        Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = object.get(key);
            if (value instanceof JSONObject) value = jsonToMap((JSONObject) value);
            else if (value instanceof JSONArray) {
                JSONArray array = (JSONArray) value;
                ArrayList<Object> list = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    Object item = array.get(i);
                    if (item instanceof JSONObject) item = jsonToMap((JSONObject) item);
                    list.add(item);
                }
                value = list;
            } else if (value == JSONObject.NULL) value = null;
            map.put(key, value);
        }
        return map;
    }

    private boolean validCollection(String collection) {
        return collection != null && ALLOWED_COLLECTIONS.contains(collection);
    }

    private FirebaseUser requireUser(String requestId) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            fail(requestId, new Exception("Inicia sesión para continuar."));
            return null;
        }
        return user;
    }

    @JavascriptInterface
    public void getAuthState(String requestId) {
        FirebaseUser user = auth.getCurrentUser();
        JSONObject result = new JSONObject();
        try {
            result.put("authenticated", user != null);
            if (user != null) result.put("user", userData(user));
        } catch (JSONException ignored) { }
        resolve(requestId, true, result);
    }

    @JavascriptInterface
    public void signUp(String email, String password, String requestId) {
        if (email == null || password == null || password.length() < 6) {
            fail(requestId, new Exception("Introduce un correo válido y una contraseña de al menos 6 caracteres."));
            return;
        }
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener(result -> {
                FirebaseUser user = result.getUser();
                if (user == null) {
                    fail(requestId, new Exception("No se pudo crear la cuenta."));
                    return;
                }
                JSONObject profile = new JSONObject();
                try {
                    profile.put("email", user.getEmail());
                    profile.put("createdAt", System.currentTimeMillis());
                } catch (JSONException ignored) { }
                Map<String, Object> profileMap;
                try { profileMap = jsonToMap(profile); }
                catch (JSONException e) { fail(requestId, e); return; }
                db.collection("users").document(user.getUid()).set(profileMap)
                    .addOnSuccessListener(v -> {
                        try {
                            JSONObject data = new JSONObject();
                            data.put("user", userData(user));
                            resolve(requestId, true, data);
                        } catch (JSONException e) { fail(requestId, e); }
                    })
                    .addOnFailureListener(e -> fail(requestId, e));
            })
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void signIn(String email, String password, String requestId) {
        auth.signInWithEmailAndPassword(email == null ? "" : email.trim(),
                password == null ? "" : password)
            .addOnSuccessListener(result -> {
                try {
                    JSONObject data = new JSONObject();
                    data.put("user", userData(result.getUser()));
                    resolve(requestId, true, data);
                } catch (JSONException e) { fail(requestId, e); }
            })
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void sendPasswordReset(String email, String requestId) {
        auth.sendPasswordResetEmail(email == null ? "" : email.trim())
            .addOnSuccessListener(v -> resolve(requestId, true, new JSONObject()))
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void signOut(String requestId) {
        auth.signOut();
        resolve(requestId, true, new JSONObject());
    }

    @JavascriptInterface
    public void saveDocument(String collection, String documentId, String json, String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        if (!validCollection(collection) || documentId == null || documentId.trim().isEmpty()) {
            fail(requestId, new Exception("Tipo de dato no permitido."));
            return;
        }
        try {
            JSONObject data = new JSONObject(json == null ? "{}" : json);
            db.collection("users").document(user.getUid())
                .collection(collection).document(documentId).set(jsonToMap(data))
                .addOnSuccessListener(v -> resolve(requestId, true, new JSONObject()))
                .addOnFailureListener(e -> fail(requestId, e));
        } catch (JSONException e) { fail(requestId, e); }
    }

    @JavascriptInterface
    public void loadDocuments(String collection, String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        if (!validCollection(collection)) {
            fail(requestId, new Exception("Tipo de dato no permitido."));
            return;
        }
        db.collection("users").document(user.getUid()).collection(collection).get()
            .addOnSuccessListener(snapshot -> {
                JSONArray rows = new JSONArray();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    JSONObject row = new JSONObject();
                    try {
                        row.put("id", doc.getId());
                        row.put("data", new JSONObject(doc.getData() == null
                                ? new java.util.HashMap<>() : doc.getData()));
                        rows.put(row);
                    } catch (JSONException ignored) { }
                }
                JSONObject result = new JSONObject();
                try { result.put("documents", rows); } catch (JSONException ignored) { }
                resolve(requestId, true, result);
            })
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void deleteDocument(String collection, String documentId, String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        if (!validCollection(collection) || documentId == null || documentId.trim().isEmpty()) {
            fail(requestId, new Exception("Tipo de dato no permitido."));
            return;
        }
        db.collection("users").document(user.getUid()).collection(collection)
            .document(documentId).delete()
            .addOnSuccessListener(v -> resolve(requestId, true, new JSONObject()))
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void savePartnerListing(String documentId, String json, String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        if (documentId == null || !documentId.matches("[A-Za-z0-9_-]{1,100}")) {
            fail(requestId, new Exception("Identificador de anuncio no válido."));
            return;
        }
        try {
            JSONObject input = new JSONObject(json == null ? "{}" : json);
            String alias = input.optString("alias", "").trim();
            String degree = input.optString("degree", "").trim();
            String course = input.optString("course", "").trim();
            String lab = input.optString("lab", "").trim();
            String group = input.optString("group", "").trim();
            String schedule = input.optString("schedule", "").trim();
            if (alias.isEmpty() || degree.isEmpty() || course.isEmpty() || lab.isEmpty()
                    || alias.length() > 24 || degree.length() > 70 || course.length() > 90
                    || lab.length() > 90 || group.length() > 40 || schedule.length() > 100) {
                fail(requestId, new Exception("Revisa los campos obligatorios y sus longitudes."));
                return;
            }
            Map<String, Object> data = new HashMap<>();
            data.put("uid", user.getUid());
            data.put("alias", alias);
            data.put("degree", degree);
            data.put("course", course);
            data.put("lab", lab);
            data.put("group", group);
            data.put("schedule", schedule);
            data.put("createdAt", System.currentTimeMillis());
            db.collection("labPartnerPosts").document(documentId).set(data)
                .addOnSuccessListener(v -> resolve(requestId, true, new JSONObject()))
                .addOnFailureListener(e -> fail(requestId, e));
        } catch (JSONException e) {
            fail(requestId, e);
        }
    }

    @JavascriptInterface
    public void loadPartnerListings(String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        db.collection("labPartnerPosts").get()
            .addOnSuccessListener(snapshot -> {
                JSONArray rows = new JSONArray();
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    JSONObject row = new JSONObject();
                    try {
                        row.put("id", doc.getId());
                        row.put("data", new JSONObject(doc.getData() == null
                                ? new java.util.HashMap<>() : doc.getData()));
                        rows.put(row);
                    } catch (JSONException ignored) { }
                }
                JSONObject result = new JSONObject();
                try { result.put("documents", rows); } catch (JSONException ignored) { }
                resolve(requestId, true, result);
            })
            .addOnFailureListener(e -> fail(requestId, e));
    }

    @JavascriptInterface
    public void deletePartnerListing(String documentId, String requestId) {
        FirebaseUser user = requireUser(requestId);
        if (user == null) return;
        if (documentId == null || !documentId.matches("[A-Za-z0-9_-]{1,100}")) {
            fail(requestId, new Exception("Identificador de anuncio no válido."));
            return;
        }
        db.collection("labPartnerPosts").document(documentId).delete()
            .addOnSuccessListener(v -> resolve(requestId, true, new JSONObject()))
            .addOnFailureListener(e -> fail(requestId, e));
    }

}
