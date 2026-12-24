import"./tikk-BF_UOyU2.js";import{f as i}from"./github-DevmxWve.js";const r=document.getElementById("all-releases");i(20).then(a=>{!r||a.length===0||!a.some(t=>{const s=t.version.replace(/^v/i,"").split(".").map(e=>parseInt(e,10)||0),n=[1,1,6];for(let e=0;e<3;e++)if((s[e]||0)!==n[e])return(s[e]||0)>n[e];return!0})||(r.innerHTML=a.map(t=>`
        <article class="glass" style="padding:24px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
            <strong style="font-size:20px;">${t.tagName}</strong>
            <span class="muted">${t.publishedAt} · ${t.sizeLabel}</span>
          </div>
          <pre style="margin:0;white-space:pre-wrap;font-family:inherit;color:var(--secondary);">${t.notes}</pre>
          <div style="margin-top:14px;"><a class="btn btn-accent btn-sm" href="${t.apkUrl}">Download APK</a></div>
        </article>
      `).join(""))});
