(function(){function len(e){return(e.innerText||'').trim().length}
var best=null,bs=0;document.querySelectorAll('article,main,[role=main],section,div,td').forEach(function(e){var s=0,n=0;for(var i=0;i<e.children.length;i++){var c=e.children[i];if(/^(P|H2|H3|BLOCKQUOTE|UL|OL|PRE|FIGURE)$/.test(c.tagName)){var l=len(c);s+=c.tagName==='P'?Math.min(l,900):l*.3;n++}}
 if(/comment|footer|sidebar|related|menu|promo|cookie/i.test(e.className+' '+e.id))s*=.2;if(e.tagName==='ARTICLE')s*=1.3;if(n>1&&s>bs){bs=s;best=e}});
var root=best;if(root){var art=root.closest('article');if(art&&len(art)<len(root)*2.2)root=art}
if(!root||bs<350)return '';
var OK=/^(P|H1|H2|H3|H4|H5|UL|OL|LI|BLOCKQUOTE|PRE|CODE|B|STRONG|I|EM|A|IMG|FIGURE|FIGCAPTION|BR|TABLE|TR|TD|TH|TBODY|THEAD|SUP|SUB)$/,NO=/^(SCRIPT|STYLE|NOSCRIPT|IFRAME|FORM|BUTTON|INPUT|SELECT|TEXTAREA|NAV|ASIDE|FOOTER|SVG|VIDEO|AUDIO|TEMPLATE)$/;
function esc(s){return s.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;')}
function u(s){try{var x=new URL(s,location.href);return/^https?:$/.test(x.protocol)?esc(x.href):''}catch(e){return''}}
function walk(n){if(n.nodeType===3)return esc(n.nodeValue);if(n.nodeType!==1)return'';var t=n.tagName.toUpperCase();if(NO.test(t))return'';var cs=getComputedStyle(n);if(cs.display==='none'||cs.visibility==='hidden')return'';
 if(t==='IMG'){if(n.naturalWidth&&n.naturalWidth<90)return'';var s=u(n.currentSrc||n.getAttribute('data-src')||n.getAttribute('data-original')||n.src||'');return s?'<img src="'+s+'">':''}
 var h='';n.childNodes.forEach(function(c){h+=walk(c)});if(t==='BR')return'<br>';if(!OK.test(t))return /^(DIV|SECTION)$/.test(t)&&h.trim()&&!/<(p|h\d|ul|ol|img|figure|blockquote)/.test(h)?'<p>'+h+'</p>':h;t=t.toLowerCase();if(t==='h1')t='h2';if(!h.trim())return'';if(t==='a'){var l=u(n.getAttribute('href')||'');return l?'<a href="'+l+'">'+h+'</a>':h}return'<'+t+'>'+h+'</'+t+'>'}
var h1=document.querySelector('h1');return JSON.stringify({t:((h1&&h1.innerText)||document.title).trim(),h:walk(root),m:Math.max(1,Math.round(len(root)/1100))})})()
