const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

exports.notifyBookAdded = functions.firestore
    .document("students/{studentId}")
    .onUpdate((change, context) => {
      const before = change.before.data();
      const after = change.after.data();

      const beforeBooks = before.attendanceBooks || [];
      const afterBooks = after.attendanceBooks || [];

      const newBooks = afterBooks.filter((book) => !beforeBooks.includes(book));

      if (newBooks.length > 0) {
        const studentId = context.params.studentId;
        const payload = {
          notification: {
            title: "New Book Added",
            body: "A new book has been added to your profile.",
          },
        };

        const fcmToken = after.fcmToken;
        if (fcmToken) {
          return admin.messaging()
              .sendToDevice(fcmToken, payload)
              .then(() => console.log(`Notification sent to ${studentId}`))
              .catch((err) => console.error(err));
        }
      }

      return null;
    });
