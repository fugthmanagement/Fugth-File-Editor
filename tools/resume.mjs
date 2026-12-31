/* Conservative resume suggestions. Never extracts DOB/SSN or guesses eligibility. */
export const extractSuggestions=text=>{
 const t=String(text).slice(0,100000),lines=t.split(/\r?\n/).map(x=>x.trim()).filter(Boolean),out={};
 const email=t.match(/\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b/i);if(email)out.email=email[0];
 const phone=t.match(/(?:\+1[ .-]?)?(?:\(\d{3}\)|\b\d{3})[ .-]?\d{3}[ .-]?\d{4}\b/);if(phone)out.phone=phone[0];
 const ln=t.match(/https?:\/\/(?:www\.)?linkedin\.com\/in\/[\w-]+/i);if(ln)out.linkedin=ln[0];
 const first=lines[0];if(first&&/^[\p{L}][\p{L}'’-]+(?:[ ]+[\p{L}][\p{L}'’-]+){1,3}$/u.test(first)&&!/\b(resume|curriculum|vitae|professional|summary|experience)\b/i.test(first)){const parts=first.split(/\s+/);out.fullName=first;out.firstName=parts[0];out.lastName=parts.at(-1);if(parts.length>2)out.middleName=parts.slice(1,-1).join(' ')}
 const labelled={street:['address','street address','mailing address'],city:['city'],state:['state'],zip:['zip','zip code','postal code'],school:['college','university','school','school name'],degree:['degree','degree type'],major:['major','field of study'],employer:['current employer','most recent employer','employer'],jobTitle:['current job title','most recent job title','job title'],skills:['skills','technical skills'],certifications:['certifications'],languages:['languages','languages spoken']};
 for(const line of lines){const sep=line.indexOf(':');if(sep<1||sep>60)continue;const label=line.slice(0,sep).trim().toLowerCase(),value=line.slice(sep+1).trim();if(!value||value.length>500)continue;for(const [key,aliases] of Object.entries(labelled))if(!out[key]&&aliases.includes(label))out[key]=value;}
 const cityLine=lines.map(l=>l.match(/^([A-Za-z][A-Za-z .'-]+),\s*([A-Z]{2})\s+(\d{5}(?:-\d{4})?)$/)).find(Boolean);if(cityLine){out.city??=cityLine[1];out.state??=cityLine[2];out.zip??=cityLine[3];}
 out.resumeText=t.slice(0,20000);return out;
};
