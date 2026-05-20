const express = require('express');
const axios = require('axios');

const router = express.Router();

function mapCategoryToType(cat){
  switch((cat||'').toLowerCase()){
    case 'libraries': return 'library';
    case 'cafes': return 'cafe';
    case 'coworking': return 'coworking_space';
    case 'schools': return 'school';
    case 'all': return '';
    default: return 'library';
  }
}

function haversineDistance(lat1, lon1, lat2, lon2){
  function toRad(x){ return x * Math.PI / 180; }
  const R = 6371e3; // meters
  const φ1 = toRad(lat1); const φ2 = toRad(lat2);
  const Δφ = toRad(lat2-lat1); const Δλ = toRad(lon2-lon1);
  const a = Math.sin(Δφ/2)*Math.sin(Δφ/2) + Math.cos(φ1)*Math.cos(φ2)*Math.sin(Δλ/2)*Math.sin(Δλ/2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
  return R * c;
}

router.get('/nearby', async (req, res) => {
  const lat = parseFloat(req.query.lat);
  const lng = parseFloat(req.query.lng);
  const category = req.query.category || 'libraries';
  if (Number.isNaN(lat) || Number.isNaN(lng)) return res.status(400).json({error:'lat/lng required'});

  const types = mapCategoryToType(category);
  const key = process.env.GOOGLE_MAPS_API_KEY;
  const radius = 2000;

  try {
    const params = new URLSearchParams();
    params.append('location', `${lat},${lng}`);
    params.append('radius', String(radius));
    if (types) params.append('type', types);
    params.append('key', key);

    const url = `https://maps.googleapis.com/maps/api/place/nearbysearch/json?${params.toString()}`;
    const r = await axios.get(url);
    const results = Array.isArray(r.data.results) ? r.data.results : [];

    let places = results.map(p => {
      const loc = p.geometry && p.geometry.location ? p.geometry.location : {lat:0,lng:0};
      const distance = haversineDistance(lat, lng, loc.lat, loc.lng);
      return {
        name: p.name,
        address: p.vicinity || p.formatted_address || '',
        lat: loc.lat,
        lng: loc.lng,
        rating: p.rating || 0,
        openNow: p.opening_hours ? !!p.opening_hours.open_now : false,
        category: category,
        placeId: p.place_id,
        distance: Math.round(distance)
      };
    });

    // If schools category, add hardcoded MSI at top
    if (category === 'schools' || category === 'schools'){
      const msiLat = 36.7127, msiLng = 3.1824;
      const d = Math.round(haversineDistance(lat, lng, msiLat, msiLng));
      places.unshift({
        name: 'MSI - École Nationale Supérieure d\'Informatique',
        address: 'BP 68M, Oued Smar, Alger',
        lat: msiLat,
        lng: msiLng,
        rating: 0,
        openNow: false,
        category: 'school',
        placeId: 'msi_hardcoded',
        distance: d
      });
    }

    places = places.sort((a,b) => a.distance - b.distance).slice(0,15);
    return res.json(places);
  } catch (error) {
    console.error('maps nearby error', error && error.message ? error.message : error);
    return res.status(500).json({error: 'maps error'});
  }
});

router.get('/directions', async (req, res) => {
  const placeId = req.query.placeId;
  if (!placeId) return res.status(400).json({error:'placeId required'});
  const key = process.env.GOOGLE_MAPS_API_KEY;
  try {
    const url = `https://maps.googleapis.com/maps/api/place/details/json?place_id=${encodeURIComponent(placeId)}&key=${key}`;
    const r = await axios.get(url);
    const p = r.data && r.data.result ? r.data.result : null;
    if (!p) return res.status(404).json({error:'not found'});
    const loc = p.geometry && p.geometry.location ? p.geometry.location : {lat:0,lng:0};
    const mapsUrl = `https://www.google.com/maps/dir/?api=1&destination=${loc.lat},${loc.lng}`;
    return res.json({name: p.name, address: p.formatted_address || p.vicinity || '', lat: loc.lat, lng: loc.lng, mapsUrl});
  } catch (error) {
    console.error('maps directions error', error && error.message ? error.message : error);
    return res.status(500).json({error:'maps error'});
  }
});

module.exports = router;
