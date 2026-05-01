commu_bridge_world:
  type: world
  events:
    on system time secondly:
    - narrate "Use /commu var get <player> emily_affection emily to emit a query event."

    on custom event id:commu:var_query:
    - narrate "Commu var query -> <context.variable> = <context.value> for <context.player>"

    on custom event id:commu:page_open:
    - narrate "Opened <context.page> for <context.player> on <context.npc_key>"

commu_bridge_examples:
  type: task
  script:
  - execute as_server "commu var set <player.name> emily_affection 10 emily"
  - execute as_server "commu var add <player.name> emily_affection 5 emily"
  - execute as_server "commu var get <player.name> emily_affection emily"
  - narrate "PAPI example: %commu_var_emily_affection__emily%"
