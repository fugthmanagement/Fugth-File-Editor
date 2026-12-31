const protectedQ=/\b(ssn|social security|date of birth|birthdate|password|bank account|routing number|credit card|passport|citizenship|immigration status|work authorization|sponsorship|criminal|conviction|felony|misdemeanor|race|ethnicity|gender|disability|veteran|medical|signature|certify|attest|consent|selective service|background check|relatives|fired|terminated)\b/i;
const safe=(v,cap)=>typeof v==='string'&&v.trim()&&v.length<=cap&&!/\b\d{3}-\d{2}-\d{4}\b|\b(?:\d[ -]?){13,19}\b|^\d{9}$/.test(v);
export function parseProfilePack(raw,schema){
 if(raw?.format!=='fugth-apply-profile-v1'||!raw.profile||typeof raw.profile!=='object'||Array.isArray(raw.profile))throw Error('Invalid private profile pack');
 let profile={};for(const f of schema){const v=raw.profile[f.key];if(!['Sensitive','Review','References'].includes(f.section)&&f.mode!=='sensitive'&&safe(v,f.key==='resumeText'?20000:3000))profile[f.key]=v.trim();}
 let answerCards=[];for(const c of Array.isArray(raw.answerCards)?raw.answerCards.slice(0,50):[]){if(c?.reviewRequired!==true||!safe(c.question,400)||!safe(c.answer,3000)||protectedQ.test(c.question))continue;
 answerCards.push({question:c.question.trim(),answer:c.answer.trim(),category:String(c.category||'General').slice(0,80),reviewRequired:true});}
 return {profile,answerCards};
}
