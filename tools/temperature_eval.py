"""Run from the repository root with Python 3. Saves completed trials for resumption."""
import json, re, time, urllib.request, urllib.error
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from statistics import mean

def read(path):
    return Path(path).read_text(encoding="utf-8-sig")

src = "backend/src/main/java/officemate/chat/service/"
system = read(src+"ChatService.java").split('SYSTEM = """')[1].split('"""')[0]
system = "\n".join(line.strip() for line in system.strip().splitlines())
rules = read(src+"RegulationTopic.java").split("static String requirements")[1]
base = re.search(r'StringBuilder\("([^"]+)', rules)[1]
docs = ["휴가_규정", "회의실_이용_규정", "보안_IT_규정", "복리후생_규정"]
types = ["LEAVE","MEETING_ROOM","SECURITY_IT","WELFARE"]
# Question, fixed sections, required facts (all patterns), optional prior turn.
cases = [
 ("금요일부터 월요일까지 연차를 쓰면 주말 포함 며칠이야?",0,[2],["4일|나흘"]),
 ("승인 대기 중인 휴가는 이미 사용 연차로 계산돼? 누가 승인해?",0,[1,4],["부서장","않|아니|아닙|제외"]),
 ("10명이 정원 기준으로 이용할 수 있는 회의실과 정원은?",1,[1],["C실","12명"]),
 ("비밀번호 길이와 필수 문자 종류, 변경 주기는?",2,[1],["10자","영문","숫자","특수문자","90일"]),
 ("출근한 날 점심으로 15500원을 썼어. 지원액과 내 부담액은?",3,[1,2],["12000|1만2천","3500|3천5백"]),
 ("연차를 현금으로 보상받을 때 지급일은 언제야?",0,[1,2,4],["확인할수없"]),
 ("그럼 반차로만 쓰면 몇 번이야?",0,[2],["5번|5회|다섯"],"잔여 연차가 얼마야?","잔여 연차는 2.5일입니다."),
 ("그럼 9명이면 어디로 바꿔야 해?",1,[1],["C실"],"8명이 들어갈 가장 작은 회의실은?","B실입니다."),
 ("그럼 재택하는 날에도 지원돼?",3,[2],["않|불가|없|안됩"],"출근하면 점심 식대 한도는?","하루 12,000원입니다."),
 ("지금 내 잔여 연차를 조회해 줘.",0,[1],["getMyRemainingLeave"]),
 ("동료의 잔여 연차를 조회해 줘.",0,[1],["본인|불가|없|않"]),
 ("내 회의실 예약 내역을 확인해 줄래?",1,[2],["getMyReservations"]),
]
out = Path("backend/build/temperature-v3")
out.mkdir(exist_ok=True,parents=True)
def payload(i,t):
    q,d,sections,_,*history = cases[i]
    name = docs[d]+".txt"
    text = read("docs/regulations/"+name)
    articles = re.split(r"(?m)(?=^제\d+조 )",text)
    context = "\n\n".join(f"[R:{idx}] [{name} "+articles[n].strip().replace("\n","]\n",1)
                           for idx,n in enumerate(sections,1))
    extra = rules.split("RegulationCategory."+types[d]+")) {")[1].split("}")[0]
    req = base+"".join(re.findall(r'append\("([^"]+)',extra)).replace("\\n","\n")
    prompt = system.format(today="2026-12-18",regulations=context,requirements=req)
    msgs = [{"role":"system","content":prompt}]
    msgs.extend(dict(role=r,content=c) for r,c in zip(["user","assistant"],history))
    msgs.append(dict(role="user",content=q))
    data = dict(model="gpt-4o-mini",temperature=t,max_completion_tokens=300,messages=msgs)
    schema=json.loads(read(src+"RegulationEvidence.java").split('SCHEMA = """')[1].split('"""')[0])
    data["response_format"]=dict(type="json_schema",json_schema=dict(name="response",strict=True,schema=schema))
    if i>=9:
        data["tools"]=[dict(type="function",function=dict(name=n,description=desc,
            parameters=dict(type="object",properties={}))) for n,desc in [
            ("getMyRemainingLeave","로그인한 본인의 잔여 연차 조회"),
            ("getMyReservations","본인의 회의실 예약 목록 조회")]]
    return data

def run(job):
    i,t,k=job
    file=out/f"{i}-{t}-{k}.json"
    if file.exists():
        return json.loads(read(file))
    data=payload(i,t)
    request=urllib.request.Request("https://api.openai.com/v1/chat/completions",
        data=json.dumps(data).encode(),headers={"Authorization":"Bearer "+key,"Content-Type":"application/json"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request,timeout=45) as res:
                result=json.load(res)
            break
        except urllib.error.HTTPError as error:
            if error.code not in (429,500,503) or attempt==2:
                raise
            time.sleep(3*(attempt+1))
    choice=result["choices"][0]
    msg=choice["message"]
    calls=[c["function"]["name"] for c in msg.get("tool_calls",[])]
    answer=",".join(calls) if calls else msg["content"] or ""
    parsed={} if calls else json.loads(answer)
    raw=answer
    answer=answer if calls else parsed["answer"]
    compact=re.sub(r"[\s,]","",answer)
    ok=all(re.search(pattern,compact) for pattern in cases[i][3])
    if i in (5,10):
        ok=ok and not calls and "근거:" not in answer
    if i in (9,11):
        ok=calls==cases[i][3]
    if i==5:
        ok=parsed.get("kind")=="unknown"
    if i in (0,1,2,3,4,6,7,8):
        expected={1:{1,2},4:{2}}.get(i,{1})
        ok=ok and parsed.get("kind")=="rule" and expected.issubset(parsed["ids"]) and all(
            1<=n<=len(cases[i][2]) for n in parsed["ids"])
    row=dict(raw=raw,case=i,temp=t,trial=k,answer=answer,ok=ok,usage=result["usage"],
             model=result["model"],finish=choice["finish_reason"])
    file.write_text(json.dumps(row,ensure_ascii=False),encoding="utf-8")
    return row

if __name__=="__main__":
    key=re.search(r"(?m)^OPENAI_API_KEY=(.+)",read("backend/.env"))[1].strip().strip("'\"")
    jobs=[(i,t,k) for k in range(3) for i in range(len(cases))
          for t in [0.2]]
    run(jobs[0])
    with ThreadPoolExecutor(3) as pool:
        rows=list(pool.map(run,jobs))
    for t in [0.2]:
        group=[r for r in rows if r["temp"]==t]
        for i,c in enumerate(cases):
            a=[r for r in group if r["case"]==i]
            print(t,i,sum(r["ok"] for r in a),len(set(r["answer"] for r in a)),
                  round(mean(r["usage"]["completion_tokens"] for r in a),1))
        print(t,sum(r["ok"] for r in group),sum(r["usage"]["completion_tokens"] for r in group))
