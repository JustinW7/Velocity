// ==UserScript==
// @name Velocity Playback Speed
// @namespace velocity.study
// @version 1.2
// @match https://www.youtube.com/*
// @match https://m.youtube.com/*
// @run-at document-start
// @grant none
// ==/UserScript==
(function(){
 'use strict';
 let request=null, lastAttempt=0, lastVideo=null;
 function capture(){
  const u=new URL(location.href), id=u.searchParams.get('v');
  const raw=u.searchParams.get('velocity_speed')||new URLSearchParams(u.hash.slice(1)).get('velocity_speed');
  const speed=Number(raw);
  if(id&&raw&&Number.isFinite(speed)&&speed>=0.5&&speed<=2){request={id,speed};try{sessionStorage.setItem('velocityRequest',JSON.stringify(request))}catch{}}
  if(!request)try{request=JSON.parse(sessionStorage.getItem('velocityRequest'))}catch{}
  if(request&&id&&id!==request.id){request=null;try{sessionStorage.removeItem('velocityRequest')}catch{}}
  return u.pathname==='/watch'&&request&&id===request.id?request:null;
 }
 function status(msg){if(!document.body)return;let e=document.getElementById('velocity-speed-status');if(!e){e=document.createElement('div');e.id='velocity-speed-status';e.style.cssText='position:fixed;bottom:80px;left:12px;z-index:9999;background:#142236;color:white;padding:7px;border-radius:8px;font:12px sans-serif;pointer-events:none';document.body.append(e)}e.textContent=msg;}
 capture();
 function apply(){const r=capture();if(!r){document.getElementById('velocity-speed-status')?.remove();return;}
 const player=document.querySelector('#movie_player');const video=player?.querySelector('video')||document.querySelector('video.html5-main-video')||document.querySelector('video');
 if(!video||video.readyState<1){status('Velocity: waiting for video · '+r.speed+'×');return;}
 if(player?.classList.contains('ad-showing')||player?.classList.contains('ad-interrupting'))return;
 if(Math.abs(video.playbackRate-r.speed)<0.01){status('Velocity: '+r.speed+'× verified');return;}
 if(Date.now()-lastAttempt<700&&lastVideo===video)return;lastAttempt=Date.now();lastVideo=video;
 try{if(typeof player?.setPlaybackRate==='function')player.setPlaybackRate(r.speed);}catch{}
 try{if(Math.abs(video.playbackRate-r.speed)>=0.01)video.playbackRate=r.speed;}catch{}
 status(Math.abs(video.playbackRate-r.speed)<0.01?'Velocity: '+r.speed+'× verified':'Velocity: retrying '+r.speed+'×');
 }
 setInterval(apply,800);document.addEventListener('loadedmetadata',apply,true);document.addEventListener('playing',apply,true);document.addEventListener('yt-navigate-finish',apply);
})();
