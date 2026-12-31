/* Conservative resume suggestions. Never extracts DOB/SSN or guesses eligibility. */
export const extractSuggestions=text=>{
 const t=String(text).slice(0,100000),lines=t.split(/\r?\n/).map(x=>x.trim()).filter(Boolean),out={};
 const email=t.match(/\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b/i);if(email)out.email=email[0];
 const phone=t.match(/(?:\+1[ .-]?)?(?:\(\d{3}\)|\b\d{3})[ .-]?\d{3}[ .-]?\d{4}\b/);if(phone)out.phone=phone[0];
 const ln=t.match(/https?:\/\/(?:www\.)?linkedin\.com\/in\/[\w-]+/i);if(ln)out.linkedin=ln[0];
 const first=lines[0];if(first&&/^[\p{L}][\p{L}'’-]+(?:[ ]+[\p{L}][\p{L}'’-]+){1,3}$/u.test(first)&&!/\b(resume|curriculum|vitae|professional|summary|experience)\b/i.test(first)){const parts=first.split(/\s+/);out.fullName=first;out.firstName=parts[0];out.lastName=parts.at(-1);if(parts.length>2)out.middleName=parts.slice(1,-1).join(' ')}
 out.resumeText=t;return out;
};
