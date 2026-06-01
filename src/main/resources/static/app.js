const { createApp } = Vue;
const API = axios.create({ baseURL: '/api' });

function retry(fn, maxRetries, delayMs) {
    return new Promise((resolve, reject) => {
        function attempt(n) {
            fn().then(resolve).catch(e => {
                if (n < maxRetries) setTimeout(() => attempt(n + 1), delayMs);
                else reject(e);
            });
        }
        attempt(0);
    });
}

const app = createApp({
    data() {
        return {
            currentRoute: 'ammo', currentEventId: null,
            ammoList: [], targetList: [], locationList: [], eventList: [], resultList: [],
            showAmmoModal: false, showTargetModal: false, showLocationModal: false,
            ammoForm: {}, targetForm: {}, locationForm: {},
            eventForm: { impactAngle: 60, impactVelocity: 800, burstAltitude: 0 },
            eventSubmitting: false,
            toastMsg: '', toastType: 'success',
            locationMap: null, eventMap: null, resultMap: null,
            replayMap: null, locationMarkers: [],
            showReplay: false, replayEventId: null, replayPhase: 'idle',
            replayHitCount: 0, _replayLayers: [], _flyMarker: null,
        };
    },
    methods: {
        hashRoute() {
            const h = (window.location.hash || '#/').replace('#/', '') || 'ammo';
            const map = { ammo:'ammo', targets:'targets', locations:'locations', events:'events', results:'results' };
            const prev = this.currentRoute;
            this.currentRoute = map[h] || 'ammo';
            if (this.currentRoute !== 'results') this.currentEventId = null;
            if (prev !== this.currentRoute) {
                this.$nextTick(() => {
                    this.loadMapsForRoute(0);
                });
            }
        },

        loadMapsForRoute(attempt) {
            const m = this.currentRoute;
            if (m === 'locations') this.tryInitMap('locationMap', () => this.doInitLocationMap(), attempt);
            else if (m === 'events') this.tryInitMap('eventMap', () => this.doInitEventMap(), attempt);
            else if (m === 'results' && this.currentEventId) this.tryInitMap('resultMap', () => this.doInitResultMap(), attempt);
        },

        tryInitMap(mapId, initFn, attempt) {
            const el = document.getElementById(mapId);
            if (!el || el.offsetWidth === 0 || el.offsetHeight === 0) {
                if (attempt < 5) {
                    setTimeout(() => this.tryInitMap(mapId, initFn, attempt + 1), 200 + attempt * 100);
                }
                return;
            }
            initFn();
        },

        async loadRouteData() {
            await Promise.all([this.fetchAmmo(), this.fetchTargets(), this.fetchLocations(), this.fetchEvents()]);
        },

        async fetchAmmo()  { const r = await API.get('/ammunition'); this.ammoList = r.data; },
        async fetchTargets() { const r = await API.get('/targets'); this.targetList = r.data; },
        async fetchLocations() { const r = await API.get('/locations'); this.locationList = r.data; },
        async fetchEvents() { const r = await API.get('/events'); this.eventList = r.data; },

        // =========== AMMO ===========
        openAmmoModal(item) { this.ammoForm = item ? { ...item } : {}; this.showAmmoModal = true; },
        async saveAmmo() {
            try {
                if (this.ammoForm.id) await API.put('/ammunition/' + this.ammoForm.id, this.ammoForm);
                else await API.post('/ammunition', this.ammoForm);
                this.showAmmoModal = false; await this.fetchAmmo(); this.showToast('弹药保存成功');
            } catch (e) { this.showToast('保存失败', 'error'); }
        },
        async deleteAmmo(id) { if (!confirm('确认删除?')) return; await API.delete('/ammunition/'+id); await this.fetchAmmo(); this.showToast('已删除'); },

        // =========== TARGET ===========
        openTargetModal(item) { this.targetForm = item ? { ...item } : {}; this.showTargetModal = true; },
        async saveTarget() {
            try {
                if (this.targetForm.id) await API.put('/targets/' + this.targetForm.id, this.targetForm);
                else await API.post('/targets', this.targetForm);
                this.showTargetModal = false; await this.fetchTargets(); this.showToast('目标保存成功');
            } catch (e) { this.showToast('保存失败', 'error'); }
        },
        async deleteTarget(id) { if (!confirm('确认删除?')) return; await API.delete('/targets/'+id); await this.fetchTargets(); this.showToast('已删除'); },

        // =========== LOCATION ===========
        openLocationModal(item) {
            if (item) {
                this.locationForm = { id:item.id, name:item.name, longitude:item.longitude, latitude:item.latitude, altitude:item.altitude, targetId:item.target?item.target.id:null };
            } else {
                this.locationForm = { longitude:'', latitude:'', targetId:null, name:'', altitude:'' };
            }
            this.showLocationModal = true;
        },
        async saveLocation() {
            if (!this.locationForm.targetId && !this.locationForm.id) { this.showToast('请先选择所属目标','error'); return; }
            const lon = parseFloat(this.locationForm.longitude), lat = parseFloat(this.locationForm.latitude);
            if (isNaN(lon)||isNaN(lat)||lon<-180||lon>180||lat<-90||lat>90) { this.showToast('经纬度无效','error'); return; }
            try {
                const p = { name:this.locationForm.name||null, longitude:lon, latitude:lat, altitude:this.locationForm.altitude?parseFloat(this.locationForm.altitude):null };
                if (this.locationForm.id) await API.put('/locations/'+this.locationForm.id, p);
                else await API.post('/targets/'+this.locationForm.targetId+'/locations', p);
                this.showLocationModal = false; await this.fetchLocations();
                this.$nextTick(() => this.tryInitMap('locationMap', () => this.doInitLocationMap(), 0));
                this.showToast('位置保存成功');
            } catch(e) { this.showToast('保存失败: '+(e.response?.data?.message||e.message), 'error'); }
        },
        async deleteLocation(id) { if (!confirm('确认删除?')) return; await API.delete('/locations/'+id); await this.fetchLocations(); this.$nextTick(() => this.tryInitMap('locationMap', () => this.doInitLocationMap(), 0)); this.showToast('已删除'); },

        // =========== EVENT ===========
        async submitEvent() {
            if (!this.eventForm.ammunitionId) { this.showToast('请选择弹药','error'); return; }
            if (!this.eventForm.burstLongitude||!this.eventForm.burstLatitude) { this.showToast('请设定炸点坐标','error'); return; }
            this.eventSubmitting = true;
            try {
                await API.post('/events', {
                    eventTime: new Date().toISOString(), ammunition: { id: parseInt(this.eventForm.ammunitionId) },
                    burstLongitude: parseFloat(this.eventForm.burstLongitude), burstLatitude: parseFloat(this.eventForm.burstLatitude),
                    burstAltitude: this.eventForm.burstAltitude?parseFloat(this.eventForm.burstAltitude):0,
                    trajectoryType: this.eventForm.trajectoryType||null, impactAngle: this.eventForm.impactAngle?parseFloat(this.eventForm.impactAngle):null,
                    impactVelocity: this.eventForm.impactVelocity?parseFloat(this.eventForm.impactVelocity):null,
                    burstHeightType: this.eventForm.burstHeightType||null,
                });
                this.showToast('打击事件已提交，正在计算...');
                await this.fetchEvents();
                this.$nextTick(() => this.tryInitMap('eventMap', () => this.doInitEventMap(), 0));
            } catch(e) { this.showToast('提交失败','error'); }
            this.eventSubmitting = false;
        },
        async viewEventResults(eventId) {
            this.currentEventId = eventId; this.currentRoute = 'results';
            try {
                const r = await API.get('/events/'+eventId+'/results'); this.resultList = r.data;
                this.$nextTick(() => { setTimeout(() => this.tryInitMap('resultMap', () => this.doInitResultMap(), 0), 300); });
            } catch(e) { this.showToast('获取结果失败','error'); }
        },

        // =========== MAP INITS ===========
        doInitLocationMap() {
            if (!this.locationMap) {
                this.locationMap = L.map('locationMap').setView([23.5,121.3], 11);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution:'&copy; OSM', maxZoom:18 }).addTo(this.locationMap);
                this.locationMap.on('click', e => {
                    if (!this.showLocationModal) this.openLocationModal();
                    this.$nextTick(() => { this.locationForm.longitude = e.latlng.lng.toFixed(6); this.locationForm.latitude = e.latlng.lat.toFixed(6); });
                });
            }
            if (this.locationMarkers) this.locationMarkers.forEach(m => this.locationMap.removeLayer(m));
            this.locationMarkers = [];
            this.locationList.forEach(l => {
                if (!l.latitude||!l.longitude) return;
                const m = L.marker([l.latitude,l.longitude]).bindPopup('<b>'+(l.name||'位置')+'</b><br>目标: '+(l.target?l.target.name:'')+'<br><small>'+l.longitude.toFixed(4)+', '+l.latitude.toFixed(4)+'</small>').addTo(this.locationMap);
                this.locationMarkers.push(m);
            });
            this.locationMap.invalidateSize();
        },

        doInitEventMap() {
            if (!this.eventMap) {
                this.eventMap = L.map('eventMap').setView([23.5,121.3], 11);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution:'&copy; OSM', maxZoom:18 }).addTo(this.eventMap);
                this.eventMap.on('click', e => {
                    this.eventForm.burstLongitude = e.latlng.lng.toFixed(6); this.eventForm.burstLatitude = e.latlng.lat.toFixed(6);
                    L.popup().setLatLng(e.latlng).setContent('炸点<br>'+e.latlng.lat.toFixed(4)+', '+e.latlng.lng.toFixed(4)).openOn(this.eventMap);
                });
            }
            this.eventMap.eachLayer(layer => { if (layer instanceof L.CircleMarker&&!(layer instanceof L.Marker)) this.eventMap.removeLayer(layer); });
            this.locationList.forEach(l => {
                if (!l.latitude||!l.longitude) return;
                L.circleMarker([l.latitude,l.longitude], { radius:4, color:'#64748b', fillColor:'#94a3b8', fillOpacity:0.35, weight:1 })
                    .bindPopup('<b>'+(l.name||'目标')+'</b><br>'+(l.target?l.target.name:'')).addTo(this.eventMap);
            });
            this.eventMap.invalidateSize();
        },

        async doInitResultMap() {
            if (!this.resultMap) {
                this.resultMap = L.map('resultMap').setView([23.5,121.3], 11);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution:'&copy; OSM', maxZoom:18 }).addTo(this.resultMap);
            }
            this.resultMap.eachLayer(layer => { if (layer instanceof L.Marker||layer instanceof L.CircleMarker||layer instanceof L.Circle) this.resultMap.removeLayer(layer); });
            try {
                const r = await API.get('/events/'+this.currentEventId); const evt = r.data;
                if (evt.burstLatitude&&evt.burstLongitude) {
                    L.marker([evt.burstLatitude,evt.burstLongitude], { icon: L.divIcon({ className:'', html:'💥', iconSize:[24,24], iconAnchor:[12,12] }) }).bindPopup('炸点').addTo(this.resultMap);
                    L.circle([evt.burstLatitude,evt.burstLongitude], { radius:3000, color:'#ef4444', fillOpacity:0.03, weight:1 }).addTo(this.resultMap);
                }
            } catch(e){}
            const lc = { '摧毁':'#dc2626', '重度':'#ea580c', '中度':'#eab308', '轻度':'#3b82f6', '无毁伤':'#94a3b8' };
            const bounds = [];
            this.resultList.forEach(r => {
                if (r.latitude&&r.longitude) {
                    L.circleMarker([r.latitude,r.longitude], { radius:8, color:lc[r.damageLevel]||'#94a3b8', fillColor:lc[r.damageLevel]||'#94a3b8', fillOpacity:0.7, weight:2 })
                        .bindPopup('<b>'+r.targetName+'</b><br>毁伤: '+r.damageLevel+'<br>距离: '+(r.distance?r.distance.toFixed(0):'-')+'m<br>评分: '+(r.overallDamageScore?r.overallDamageScore.toFixed(1):'-')).addTo(this.resultMap);
                    bounds.push([r.latitude,r.longitude]);
                }
            });
            if (bounds.length>0) this.resultMap.fitBounds(bounds, { padding:[50,50], maxZoom:14 });
            this.resultMap.invalidateSize();
        },

        // =========== REPLAY ===========
        async openReplay(eventId) {
            this.replayEventId = eventId; this.showReplay = true; this.replayPhase = 'loading';
            this._replayLayers = []; this._flyMarker = null;
            this.$nextTick(async () => {
                await this.$nextTick();
                await this.$nextTick();
                this.initReplayMap();
                await this.prepareReplayData(eventId);
                if (this.showReplay) this.runReplay();
            });
        },

        initReplayMap() {
            const el = document.getElementById('replayMap');
            if (!el) return;
            if (this.replayMap) { this.replayMap.remove(); this.replayMap = null; }
            this.replayMap = L.map('replayMap').setView([23.5,121.3], 11);
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution:'&copy; OSM', maxZoom:18 }).addTo(this.replayMap);
            setTimeout(() => this.replayMap.invalidateSize(), 200);
        },

        async prepareReplayData(eventId) {
            try {
                const evtR = await API.get('/events/'+eventId); const evt = evtR.data;
                const resR = await API.get('/events/'+eventId+'/results');
                const results = resR.data;
                const pts = results.filter(r => r.latitude&&r.longitude);

                let avgLat=23.5, avgLon=121.3;
                if (pts.length>0) { avgLat=pts.reduce((s,r)=>s+r.latitude,0)/pts.length; avgLon=pts.reduce((s,r)=>s+r.longitude,0)/pts.length; }

                const blon=evt.burstLongitude, blat=evt.burstLatitude;
                const dx=blon-avgLon, dy=blat-avgLat;
                const d=Math.sqrt(dx*dx+dy*dy);
                const ux=d>0?dx/d:1, uy=d>0?dy/d:0;
                const launchDist=0.06;

                this._replayPath = [];
                for (let i=0;i<=30;i++) { const t=i/30; this._replayPath.push({ lat:blat-uy*launchDist*(1-t), lon:blon-ux*launchDist*(1-t) }); }
                this._replayBurst = { lat:blat, lon:blon };
                this._replayTargets = pts.map(r => ({ lat:r.latitude, lon:r.longitude, name:r.targetName, level:r.damageLevel }));
                this.replayHitCount = pts.filter(r => r.damageLevel!=='无毁伤').length;

                const allPts = [...this._replayPath.map(p=>[p.lat,p.lon]), ...this._replayTargets.map(t=>[t.lat,t.lon]), [blat,blon]];
                this.replayMap.fitBounds(allPts, { padding:[40,40], maxZoom:14 });
            } catch(e) { this.showToast('回放数据加载失败','error'); this.closeReplay(); }
        },

        runReplay() {
            if (!this.replayMap||!this._replayPath) { this.closeReplay(); return; }
            // Clean
            this._replayLayers.forEach(l=>{ try{this.replayMap.removeLayer(l);}catch(e){} }); this._replayLayers=[];
            if (this._flyMarker) { try{this.replayMap.removeLayer(this._flyMarker);}catch(e){} this._flyMarker=null; }

            // Trajectory line
            const line = L.polyline(this._replayPath.map(p=>[p.lat,p.lon]), { color:'#f59e0b', weight:3, dashArray:'8,4', opacity:0.8 }).addTo(this.replayMap);
            this._replayLayers.push(line);

            // Burst marker (hidden until explosion)
            const burstIcon = L.divIcon({ className:'', html:'<div style="font-size:36px;line-height:36px">💥</div>', iconSize:[36,36], iconAnchor:[18,18] });

            // Flight animation
            const flyIcon = L.divIcon({ className:'', html:'<div style="width:12px;height:12px;background:#f59e0b;border:2px solid #fff;border-radius:50%;box-shadow:0 0 8px #f59e0b,0 0 14px #f59e0b"></div>', iconSize:[12,12], iconAnchor:[6,6] });

            this.replayPhase = 'flying';
            let i = 0;
            const animate = () => {
                if (!this.showReplay||i>=this._replayPath.length) { if (i>=this._replayPath.length) this.explodeInReplay(); return; }
                if (this._flyMarker) { this.replayMap.removeLayer(this._flyMarker); this._flyMarker=null; }
                this._flyMarker = L.marker([this._replayPath[i].lat,this._replayPath[i].lon], { icon:flyIcon }).addTo(this.replayMap);
                i++;
                setTimeout(animate, 50);
            };
            animate();
        },

        explodeInReplay() {
            if (!this.showReplay||!this.replayMap) return;
            if (this._flyMarker) { this.replayMap.removeLayer(this._flyMarker); this._flyMarker=null; }
            // Dim trajectory
            if (this._replayLayers.length>0) { try{this._replayLayers[0].setStyle({ color:'#94a3b8', dashArray:null, opacity:0.3 });}catch(e){} }

            this.replayPhase = 'exploding';
            const blon = this._replayBurst.lon, blat = this._replayBurst.lat;

            // Burst marker
            const bm = L.marker([blat,blon], { icon: L.divIcon({ className:'', html:'<div style="font-size:36px;line-height:36px;animation:burstPop 0.6s ease-out">💥</div>', iconSize:[36,36], iconAnchor:[18,18] }) }).addTo(this.replayMap);
            this._replayLayers.push(bm);

            // Shockwave rings
            [1000,2000,4000].forEach((r,idx) => {
                setTimeout(() => {
                    if (!this.showReplay) return;
                    const c = L.circle([blat,blon], { radius:r, color:idx===0?'#ef4444':(idx===1?'#f97316':'#eab308'), fillOpacity:0, weight:2-idx*0.5, dashArray:idx===2?'6,4':null }).addTo(this.replayMap);
                    this._replayLayers.push(c);
                }, 300*idx);
            });

            // Target damage markers
            const lc = { '摧毁':'#dc2626','重度':'#ea580c','中度':'#eab308','轻度':'#3b82f6','无毁伤':'#94a3b8' };
            setTimeout(() => {
                if (!this.showReplay) return;
                this._replayTargets.forEach((t,idx) => {
                    setTimeout(() => {
                        if (!this.showReplay) return;
                        const cm = L.circleMarker([t.lat,t.lon], { radius:10, color:lc[t.level]||'#94a3b8', fillColor:lc[t.level]||'#94a3b8', fillOpacity:0.8, weight:2 }).addTo(this.replayMap);
                        cm.bindPopup('<b>'+t.name+'</b><br>毁伤: '+t.level+'<br>完好度: '+this.integrityPercent(t.level)+'%').openPopup();
                        this._replayLayers.push(cm);
                    }, idx*200);
                });
                setTimeout(() => { this.replayPhase = 'done'; }, this._replayTargets.length*200+500);
            }, 1000);
        },

        closeReplay() {
            this.showReplay = false; this.replayPhase = 'idle';
            if (this.replayMap) { this.replayMap.remove(); this.replayMap = null; }
            this._replayLayers = []; this._flyMarker = null;
        },

        // =========== INTEGRITY ===========
        integrityPercent(level) {
            const m = { '摧毁':5, '重度':20, '中度':45, '轻度':75, '无毁伤':100 };
            return m[level] !== undefined ? m[level] : 100;
        },
        integrityColor(level) {
            const m = { '摧毁':'#dc2626', '重度':'#ea580c', '中度':'#eab308', '轻度':'#3b82f6', '无毁伤':'#22c55e' };
            return m[level] || '#22c55e';
        },

        // =========== HELPERS ===========
        formatTime(t) { return t?new Date(t).toLocaleString('zh-CN'):'-'; },
        formatCoord(lat,lon) { return (lat!=null&&lon!=null)?lon.toFixed(4)+', '+lat.toFixed(4):'-'; },
        statusLabel(s) { const m={pending:'待处理',processing:'计算中',completed:'已完成',failed:'失败'}; return m[s]||s; },
        damageBadgeClass(l) { const m={'摧毁':'badge-destroy','重度':'badge-severe','中度':'badge-moderate','轻度':'badge-light','无毁伤':'badge-none'}; return m[l]||''; },
        showToast(msg,type) { this.toastMsg=msg; this.toastType=type||'success'; clearTimeout(this._tt); this._tt=setTimeout(()=>{this.toastMsg='';},3500); },
    },
    watch: {
        currentRoute(n,o) { this.loadRouteData(); },
    },
    async mounted() {
        this.hashRoute();
        window.addEventListener('hashchange', () => this.hashRoute());
        await this.loadRouteData();
        this.$nextTick(() => setTimeout(() => this.loadMapsForRoute(0), 500));
    }
});

app.mount('#app');

// WebSocket
(function connect(){
    const p = location.protocol==='https:'?'wss:':'ws:';
    const ws = new WebSocket(p+'//'+location.host+'/ws/damage');
    ws.onmessage = function(e) {
        try {
            const msg = JSON.parse(e.data);
            if (msg.type==='event_update') { app.fetchEvents(); if (msg.status==='completed') { app.showToast('事件#'+msg.eventId+' 计算完成'); if (app.currentEventId==msg.eventId) app.viewEventResults(msg.eventId); } }
        } catch(ex){}
    };
    ws.onclose = function(){ setTimeout(connect,3000); };
    ws.onerror = function(){ ws.close(); };
})();
