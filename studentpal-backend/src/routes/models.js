const express = require('express');
const axios = require('axios');

const router = express.Router();

router.get('/gemma', async (req, res) => {
  const token = process.env.HF_TOKEN;
  const upstreamUrl = process.env.GEMMA_MODEL_URL;

  if (!upstreamUrl) {
    return res.status(500).json({
      error: 'GEMMA_MODEL_URL is not configured on the backend',
    });
  }

  try {
    const response = await axios.get(upstreamUrl, {
      responseType: 'stream',
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      timeout: 0,
      maxBodyLength: Infinity,
      maxContentLength: Infinity,
      validateStatus: status => status >= 200 && status < 400,
    });

    res.status(200);
    if (response.headers['content-type']) {
      res.setHeader('Content-Type', response.headers['content-type']);
    }
    if (response.headers['content-length']) {
      res.setHeader('Content-Length', response.headers['content-length']);
    }
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('Content-Disposition', 'attachment; filename="gemma3_1b_it_int4.bin"');

    response.data.on('error', error => {
      console.error('Gemma proxy stream error:', error.message);
      if (!res.headersSent) {
        res.status(502).json({ error: 'Failed to stream Gemma model' });
      } else {
        res.destroy(error);
      }
    });

    response.data.pipe(res);
  } catch (error) {
    console.error('Gemma proxy error:', error.message);
    res.status(502).json({ error: 'Failed to proxy Gemma model download' });
  }
});

module.exports = router;