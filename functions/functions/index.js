const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

// =========================================================================
// FUNCIÓN TEMPORAL PARA ASIGNAR ROL - EJECUTAR Y BORRAR
// =========================================================================
exports.assignAdminRoleOnce = functions.https.onCall(async (data, context) => {
    const emailToUpgrade = "ed.diaz@karolwojtylacollege.com"; // Email a modificar
    const roleToAssign = { role: "Área Administrativa" };     // Rol a asignar

    try {
        const user = await admin.auth().getUserByEmail(emailToUpgrade);
        await admin.auth().setCustomUserClaims(user.uid, roleToAssign);
        const message = `Éxito! Se asignó el rol a ${emailToUpgrade}. Ahora puedes borrar esta función.`;
        console.log(message);
        return { result: message };
    } catch (error) {
        console.error("Error al asignar rol:", error);
        throw new functions.https.HttpsError('internal', error.message);
    }
});


// =========================================================================
// HERRAMIENTA TEMPORAL PARA ARREGLAR CUENTAS DE ADMIN (VERSIÓN FINAL)
// =========================================================================
exports.grantAdminRole = functions.https.onCall(async (data, context) => {
    // CORRECCIÓN: Se imprime solo el email para evitar el error de estructura circular.
    console.log(`grantAdminRole fue llamada. Email recibido: ${data ? data.email : 'undefined'}`);

    if (!data || !data.email) {
        throw new functions.https.HttpsError(
            'invalid-argument',
            `Se requiere un objeto con la propiedad 'email'. Data recibida: ${data}`
        );
    }
    
    const email = data.email;

    try {
        const user = await admin.auth().getUserByEmail(email);
        await admin.auth().setCustomUserClaims(user.uid, { role: 'Área Administrativa' });
        return { result: `Éxito! El usuario ${email} ahora es administrador.` };
    } catch (error) {
        console.error("Error al otorgar rol de admin:", error);
        // CORRECCIÓN: Se devuelve el mensaje de error real a la app.
        throw new functions.https.HttpsError('internal', error.message, error.details);
    }
});

exports.createUser = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError('unauthenticated', 'La solicitud no tiene credenciales de autenticación.');
    }
    if (context.auth.token.role !== 'Área Administrativa') {
        throw new functions.https.HttpsError('permission-denied', 'Solo los administradores pueden crear usuarios.');
    }
    const { email, password, username, phone, role, grade } = data;
    if (!email || !password || !username || !role) {
        throw new functions.https.HttpsError('invalid-argument', 'Email, contraseña, nombre de usuario y rol son requeridos.');
    }
    try {
        const userRecord = await admin.auth().createUser({ email: email, password: password, displayName: username });
        const uid = userRecord.uid;
        await admin.auth().setCustomUserClaims(uid, { role: role });
        const userDoc = {
            username: username,
            email: email,
            phone: phone || '',
            role: role,
        };
        if (role === "Alumno" && grade) {
            userDoc.grade = grade;
        }
        await admin.firestore().collection('users').doc(uid).set(userDoc);
        return { result: `Usuario ${email} creado con éxito.` };
    } catch (error) {
        console.error("Error al crear usuario:", error);
        if (error.code === 'auth/email-already-exists') {
             throw new functions.https.HttpsError('already-exists', 'El correo electrónico ya está en uso.');
        }
        throw new functions.https.HttpsError('internal', 'Error interno al crear el usuario.');
    }
});

exports.updateUser = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'Debes estar autenticado para realizar esta acción.');
  }
  const isAdmin = context.auth.token.role === "Área Administrativa";
  if (!isAdmin) {
      throw new functions.https.HttpsError('permission-denied', 'No tienes permiso para realizar esta acción.');
  }
  const { uid, email, username, phone, newPassword, photoUrl } = data;
  if (!uid) {
    throw new functions.https.HttpsError("invalid-argument", "El UID es requerido.");
  }
  try {
    const authUpdatePayload = {};
    if (email) authUpdatePayload.email = email;
    if (newPassword) authUpdatePayload.password = newPassword;
    if (username) authUpdatePayload.displayName = username;
    if (photoUrl) authUpdatePayload.photoURL = photoUrl;
    if (Object.keys(authUpdatePayload).length > 0) {
      await admin.auth().updateUser(uid, authUpdatePayload);
    }
    const firestoreUpdatePayload = {};
    if (email) firestoreUpdatePayload.email = email;
    if (username) firestoreUpdatePayload.username = username;
    if (phone) firestoreUpdatePayload.phone = phone;
    if (photoUrl) firestoreUpdatePayload.photoUrl = photoUrl;
    if (Object.keys(firestoreUpdatePayload).length > 0) {
        const userDocRef = admin.firestore().collection("users").doc(uid);
        await userDocRef.update(firestoreUpdatePayload);
    }
    return { result: `Usuario ${uid} actualizado correctamente.` };
  } catch (error) {
    console.error(`Error interno al actualizar usuario ${uid}:`, error);
    throw new functions.https.HttpsError('internal', error.message || "Ocurrió un error interno al actualizar.", error.code);
  }
});
