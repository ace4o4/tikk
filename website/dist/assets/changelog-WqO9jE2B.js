import"./tikk-FCzj7pve.js";import{f as s}from"./github-DCeL9e7S.js";const t=document.getElementById("all-releases");s(20).then(a=>{if(t){if(a.length===0){t.innerHTML='<div class="glass" style="padding:24px;">No releases found yet. Check back soon!</div>';return}t.innerHTML=a.map(e=>`
        <article class="glass" style="padding:24px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
            <strong style="font-size:20px;">${e.tagName}</strong>
            <span class="muted">${e.publishedAt} · ${e.sizeLabel}</span>
          </div>
          <pre style="margin:0;white-space:pre-wrap;font-family:inherit;color:var(--secondary);">${e.notes}</pre>
          <div style="margin-top:14px;"><a class="btn btn-accent btn-sm" href="${e.apkUrl}">Download APK</a></div>
        </article>
      `).join("")}});
