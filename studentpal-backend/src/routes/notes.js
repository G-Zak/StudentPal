const express = require('express');
const axios = require('axios');
const Note = require('../models/Note');

const router = express.Router();

function noteToJson(note) {
  return {
    id: note._id.toString(),
    uid: note.uid,
    title: note.title || 'Untitled',
    bodyText: note.bodyText || '',
    audioPath: note.audioPath || null,
    imagePath: note.imagePath || null,
    linkedCourseId: note.linkedCourseId || null,
    aiSummary: note.aiSummary || null,
    tags: Array.isArray(note.tags) ? note.tags : [],
    createdAt: note.createdAt,
    updatedAt: note.updatedAt,
  };
}

function buildSummaryPrompt(bodyText, title) {
  const sourceText = String(bodyText || title || '').substring(0, 2000);
  return 'Summarize these student notes in 2 concise sentences. Notes: ' + sourceText;
}

async function queueGeminiSummary(noteId, bodyText, title) {
  if (!process.env.GEMINI_API_KEY) {
    return;
  }

  try {
    const response = await axios.post(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${process.env.GEMINI_API_KEY}`,
      {
        contents: [
          {
            role: 'user',
            parts: [{ text: buildSummaryPrompt(bodyText, title) }],
          },
        ],
      },
      {
        headers: {
          'Content-Type': 'application/json',
        },
      }
    );

    const summaryText = response.data?.candidates?.[0]?.content?.parts?.[0]?.text;
    if (!summaryText) {
      return;
    }

    await Note.updateOne({ _id: noteId }, { $set: { aiSummary: summaryText.trim() } });
  } catch (error) {
    console.error('Failed to generate note summary', error.message);
  }
}

router.get('/', (req, res) => {
  const uid = req.uid || (req.user && req.user.uid) || null;

  if (!uid) {
    return res.status(401).json({ error: 'Unauthorized' });
  }

  Note.find({ uid }).sort({ createdAt: -1 })
    .lean()
    .then((notes) => {
      return res.json(notes.map((note) => ({
        id: note._id.toString(),
        uid: note.uid,
        title: note.title || 'Untitled',
        bodyText: note.bodyText || '',
        audioPath: note.audioPath || null,
        imagePath: note.imagePath || null,
        linkedCourseId: note.linkedCourseId || null,
        aiSummary: note.aiSummary || null,
        tags: Array.isArray(note.tags) ? note.tags : [],
        createdAt: note.createdAt,
        updatedAt: note.updatedAt,
      })));
    })
    .catch((error) => {
      console.error('Failed to load notes', error);
      return res.status(500).json({ error: 'Failed to load notes' });
    });
});

router.post('/', async (req, res) => {
  try {
    const uid = req.uid || (req.user && req.user.uid) || null;
    if (!uid) return res.status(401).json({ error: 'Unauthorized' });

    const {
      title = '',
      bodyText = '',
      linkedCourseId = null,
      audioPath = null,
      imagePath = null,
    } = req.body || {};

    const cleanTitle = String(title || '').trim();
    const cleanBody = String(bodyText || '').trim();

    if (!cleanTitle && !cleanBody) {
      return res.status(400).json({ error: 'title or bodyText is required' });
    }

    const note = new Note({
      uid,
      title: cleanTitle || 'Untitled',
      bodyText: cleanBody,
      audioPath: audioPath || null,
      imagePath: imagePath || null,
      linkedCourseId: linkedCourseId || null,
      createdAt: new Date(),
      aiSummary: null,
    });
    const saved = await note.save();

    setImmediate(() => {
      void queueGeminiSummary(saved._id, saved.bodyText, saved.title);
    });

    return res.status(201).json({
      noteId: saved._id.toString(),
      title: saved.title,
      createdAt: saved.createdAt,
      aiSummary: null,
    });
  } catch (err) {
    console.error('Failed to save note', err);
    return res.status(500).json({ error: 'Failed to save note' });
  }
});

router.get('/:noteId', async (req, res) => {
  try {
    const uid = req.uid || (req.user && req.user.uid) || null;
    if (!uid) return res.status(401).json({ error: 'Unauthorized' });

    const note = await Note.findOne({ _id: req.params.noteId, uid });
    if (!note) {
      return res.status(404).json({ error: 'Note not found' });
    }

    return res.json(noteToJson(note));
  } catch (err) {
    console.error('Failed to load note', err);
    return res.status(500).json({ error: 'Failed to load note' });
  }
});

router.delete('/:id', async (req, res) => {
  try {
    const uid = req.uid || (req.user && req.user.uid) || null;
    if (!uid) return res.status(401).json({ error: 'Unauthorized' });

    const deleted = await Note.findOneAndDelete({ _id: req.params.id, uid });
    if (!deleted) {
      return res.status(404).json({ error: 'Note not found' });
    }

    return res.json({ deleted: true });
  } catch (err) {
    console.error('Failed to delete note', err);
    return res.status(500).json({ error: 'Failed to delete note' });
  }
});

router.put('/:id', async (req, res) => {
  try {
    const uid = req.uid || (req.user && req.user.uid) || null;
    if (!uid) return res.status(401).json({ error: 'Unauthorized' });

    const {
      title = '',
      bodyText = '',
      linkedCourseId = null,
      audioPath = null,
      imagePath = null,
    } = req.body || {};

    const cleanTitle = String(title || '').trim();
    const cleanBody = String(bodyText || '').trim();

    if (!cleanTitle && !cleanBody) {
      return res.status(400).json({ error: 'title or bodyText is required' });
    }

    const updated = await Note.findOneAndUpdate(
      { _id: req.params.id, uid },
      {
        title: cleanTitle || 'Untitled',
        bodyText: cleanBody,
        audioPath: audioPath || null,
        imagePath: imagePath || null,
        linkedCourseId: linkedCourseId || null,
      },
      { new: true }
    );

    if (!updated) {
      return res.status(404).json({ error: 'Note not found' });
    }

    return res.json(noteToJson(updated));
  } catch (err) {
    console.error('Failed to update note', err);
    return res.status(500).json({ error: 'Failed to update note' });
  }
});

module.exports = router;
