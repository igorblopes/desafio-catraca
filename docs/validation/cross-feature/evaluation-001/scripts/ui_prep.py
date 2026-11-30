import cx, json, subprocess, uuid, time
R = uuid.uuid4().hex[:6]
A = cx.S('A-ui'); A.login(cx.ORG_A)
draft = cx.new_event(A, f'XF UI Rascunho {R}', 3, 1000, publish=False)
canc = cx.new_event(A, f'XF UI Cancelado {R}', 3, 1000); j = cx.api_buy(canc, '0001')[1]; cx.wait_status(j['ticketId'], ('confirmed',), 8); cx.cancel(A, canc)
sold = cx.new_event(A, f'XF UI Esgotado {R}', 1, 1000); cx.api_buy(sold, '0001')
mg = cx.new_event(A, f'XF UI Gestao {R}', 3, 1000); m = cx.api_buy(mg, '0001')[1]
buy = cx.new_event(A, f'XF UI Compra {R}', 3, 2500)
conc = json.load(open('out/conc-events.json'))
args = dict(base=cx.BASE, pw=cx.PW, orgA=cx.ORG_A, orgB=cx.ORG_B, partEmail=cx.PART, newEmail=f'ui-{R}@example.com',
            draftName=f'XF UI Rascunho {R}', cancelledName=f'XF UI Cancelado {R}', cancelledId=canc, soldName=f'XF UI Esgotado {R}', soldId=sold,
            mgmtId=mg, mgmtName=f'XF UI Gestao {R}', mgmtCode=m['code'], buyId=buy,
            dashShots=[[conc[0], 'E4 oficial', 'ui-painel-E4-oficial.png'], [conc[1], 'E5 oficial', 'ui-painel-E5-oficial.png'], [canc, 'cancelado', 'ui-painel-cancelado.png']])
json.dump(args, open('out/ui-args.json', 'w'), indent=1)
print(subprocess.run(['node', 'ui.js', json.dumps(args)], capture_output=True, text=True).stdout)
