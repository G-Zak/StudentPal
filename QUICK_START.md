# Quick Start Guide - StudentPal Updates

## 🚀 What's New

### ✅ Fixed Issues
1. **Notes Saving** - Notes now save reliably to Firestore
2. **OCR/Text Recognition** - Improved image-to-text conversion
3. **UI Design** - Modern, clean interface with better spacing
4. **Maps** - Fully functional with all controls enabled
5. **Courses** - 12 comprehensive courses with roadmaps

---

## 📝 Using Notes

### Type a Note
1. Open app → Notes tab
2. Tap "+" button → "Type Note"
3. Enter title and content
4. Tap "Save note"
5. ✅ Note saved successfully!

### Scan a Note
1. Open app → Notes tab
2. Tap "+" button → "Scan Note"
3. Point camera at text
4. Tap capture button
5. Review recognized text
6. Edit if needed
7. Tap "Save Note"
8. ✅ Note saved with OCR text!

**Tips**:
- Use good lighting for better OCR
- Hold camera steady
- Clear, printed text works best
- You can always edit recognized text

---

## 🗺️ Using Maps

### Find Study Spots
1. Open app → Explore tab
2. Map loads automatically
3. See markers for:
   - 📚 Libraries (green)
   - ☕ Cafes (orange)
   - 💻 Coworking spaces (teal)
   - ⭐ Events (yellow)
4. Tap marker for details
5. Tap "Directions" to navigate

**Controls**:
- Pinch to zoom
- Drag to pan
- Tap compass to reset orientation
- Tap location button to center on you

---

## 📚 Using Courses

### Browse Courses
1. Open app → Search/Add tab
2. Browse 12 available courses:
   - Web Development
   - Python Programming
   - Data Science
   - Mobile Development
   - Machine Learning
   - Cloud Computing (AWS)
   - Cybersecurity
   - UI/UX Design
   - Blockchain
   - DevOps
   - React Development
   - SQL & Databases

### Start Learning
1. Tap a course card
2. View course roadmap (7 steps)
3. Each step shows:
   - Title
   - Description
   - Difficulty level
   - Estimated time
4. Tap "Start Step"
5. Complete content
6. Take quiz to test knowledge

### Take Quizzes
1. Complete a course step
2. Tap "Take Quiz"
3. Answer 6 questions:
   - 3 True/False
   - 3 Multiple Choice
4. Submit answers
5. View score and explanations
6. Pass to unlock next step

---

## 🎨 UI Improvements

### What's Better
- **Cleaner layouts** - More breathing room
- **Better colors** - Consistent primary colors
- **Larger text** - Easier to read (15-16sp)
- **Rounded buttons** - Modern Material Design
- **Better spacing** - 20dp padding throughout
- **Improved forms** - Outlined text fields
- **Better icons** - Larger, more visible

### Dark Mode
- Currently light mode only
- Dark mode coming in future update

---

## 🔧 Backend Setup (For Developers)

### Seed Courses
```bash
# Navigate to backend
cd studentpal-backend

# Install dependencies
npm install

# Set admin key in .env
echo "ADMIN_API_KEY=your_secret_key_here" >> .env

# Start server
npm start

# Seed courses (in new terminal)
curl -X POST http://localhost:3000/api/v1/seed \
  -H "x-admin-key: your_secret_key_here"

# Response: "Successfully seeded 17 courses"
```

### Environment Variables
Required in `.env`:
```
GEMINI_API_KEY=your_gemini_key
ADMIN_API_KEY=your_admin_key
MONGODB_URI=your_mongodb_uri
```

---

## 🐛 Troubleshooting

### Notes Not Saving
- Check internet connection
- Verify Firebase Auth is working
- Check Logcat for "FirestoreNotes" tag
- Ensure title is not empty

### OCR Not Working
- Use good lighting
- Hold camera steady
- Check camera permissions
- Look for "ScanNote" logs in Logcat
- Try typing note manually if OCR fails

### Map Not Loading
- Check internet connection
- Verify MAPS_API_KEY in BuildConfig
- Check location permissions
- Look for "ExploreFragment" logs
- Restart app if needed

### Courses Not Showing
- Ensure backend is running
- Check backend URL in app
- Verify courses are seeded
- Check network connectivity

---

## 📱 App Navigation

### Bottom Navigation
- **Notes** (📝) - View and create notes
- **Search** (🔍) - Browse courses
- **Add** (➕) - Quick actions
- **Chat** (💬) - AI assistant
- **Profile** (👤) - Your account

### Quick Actions
- **Voice Assistant** (🎤) - Floating button
  - "Add course" → Search
  - "Quiz" → Take quiz
  - "Where" → Explore map
  - Default → Chat

---

## 🎯 Best Practices

### For Notes
- Use descriptive titles
- Link notes to courses
- Review OCR text before saving
- Use AI summary for long notes

### For Learning
- Follow course roadmap in order
- Complete quizzes to test knowledge
- Take notes during learning
- Review difficult concepts

### For Study Spots
- Save favorite locations
- Check opening hours
- Read reviews before visiting
- Use directions feature

---

## 📊 Progress Tracking

### What's Tracked
- Notes created
- Courses started
- Quizzes completed
- Study time
- Favorite spots

### View Progress
- Profile tab → Statistics
- Course detail → Progress bar
- Quiz history → Past attempts

---

## 🔐 Privacy & Security

### Your Data
- Notes stored in Firebase (encrypted)
- Location used only when needed
- No data shared with third parties
- Delete account anytime

### Permissions
- **Camera** - For scanning notes
- **Location** - For finding study spots
- **Storage** - For saving images
- **Microphone** - For voice assistant

---

## 💡 Tips & Tricks

### Notes
- Use voice note for quick capture
- Scan multiple pages in one session
- Link notes to courses for organization
- Export notes as PDF (coming soon)

### Learning
- Set daily learning goals
- Take breaks between steps
- Review quiz explanations
- Join study groups (coming soon)

### Maps
- Filter by spot type
- Save favorites for quick access
- Check distance before visiting
- Share spots with friends (coming soon)

---

## 🆘 Need Help?

### Resources
- Check UPDATES.md for technical details
- View logs in Android Logcat
- Check Firebase Console for data
- Review backend logs for API issues

### Common Tags for Debugging
- `FirestoreNotes` - Note saving
- `ScanNote` - OCR processing
- `NotesScan` - Alternative OCR
- `ExploreFragment` - Maps
- `MainActivity` - Navigation

---

## 🎉 Enjoy StudentPal!

All features are now working smoothly. Happy learning! 📚✨
